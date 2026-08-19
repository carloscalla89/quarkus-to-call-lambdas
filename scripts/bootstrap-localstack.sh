#!/usr/bin/env bash
# Despliega en LocalStack las funciones de ejemplo que consume la aplicacion.
#
# Se ejecuta de dos formas:
#   - Automaticamente: docker-compose lo monta en /etc/localstack/init/ready.d
#   - A mano (requiere aws cli en el host): bash scripts/bootstrap-localstack.sh
set -euo pipefail

ENDPOINT="${LOCALSTACK_ENDPOINT:-http://localhost:4566}"
REGION="${AWS_DEFAULT_REGION:-us-east-1}"
ROLE="arn:aws:iam::000000000000:role/lambda-role"
WORKDIR="$(mktemp -d)"
trap 'rm -rf "$WORKDIR"' EXIT

export AWS_ACCESS_KEY_ID="${AWS_ACCESS_KEY_ID:-test}"
export AWS_SECRET_ACCESS_KEY="${AWS_SECRET_ACCESS_KEY:-test}"
export AWS_DEFAULT_REGION="$REGION"

# Dentro del contenedor existe awslocal; fuera usamos aws con --endpoint-url.
if command -v awslocal >/dev/null 2>&1; then
  aws_local() { awslocal --region "$REGION" "$@"; }
else
  aws_local() { aws --endpoint-url "$ENDPOINT" --region "$REGION" "$@"; }
fi

# Empaquetamos con python3 para no depender del comando `zip`.
make_zip() {
  python3 - "$1" "$2" <<'PY'
import sys, zipfile
zip_path, source = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_DEFLATED) as z:
    z.write(source, "index.py")
PY
}

deploy() {
  local fn_name="$1" handler_body="$2"

  printf '%s\n' "$handler_body" > "$WORKDIR/index.py"
  make_zip "$WORKDIR/$fn_name.zip" "$WORKDIR/index.py"

  if aws_local lambda get-function --function-name "$fn_name" >/dev/null 2>&1; then
    echo ">> Actualizando $fn_name"
    aws_local lambda update-function-code \
      --function-name "$fn_name" \
      --zip-file "fileb://$WORKDIR/$fn_name.zip" >/dev/null
  else
    echo ">> Creando $fn_name"
    aws_local lambda create-function \
      --function-name "$fn_name" \
      --runtime python3.11 \
      --role "$ROLE" \
      --handler index.handler \
      --timeout 10 \
      --zip-file "fileb://$WORKDIR/$fn_name.zip" >/dev/null
  fi

  aws_local lambda wait function-active-v2 --function-name "$fn_name" 2>/dev/null || true
}

deploy "echo-function" 'def handler(event, context):
    return {"received": event, "source": "echo-function"}'

deploy "greeting-function" 'def handler(event, context):
    name = event.get("name", "mundo")
    if name == "boom":
        raise ValueError("fallo provocado para probar el mapeo a 502")
    return {"message": f"Hola, {name}!", "source": "greeting-function"}'

echo ">> Funciones desplegadas:"
aws_local lambda list-functions --query 'Functions[].FunctionName' --output text
