#!/usr/bin/env bash
# Compila o projeto e roda os testes JUnit sem Maven (equivalente ao testar.ps1, para Linux/macOS/Git Bash).
# Usa os .jar do cache ~/.m2; o que faltar é baixado do Maven Central para build/libs.
#
# Uso (de dentro de sistema-bancario/):
#   bash scripts/testar.sh                      compila + roda todos os testes
#   bash scripts/testar.sh --so-compilar
#   bash scripts/testar.sh --saida build/back   pasta de compilação própria (um agente por pasta)
#   bash scripts/testar.sh --pacote servico     roda só os testes de um pacote
#   bash scripts/testar.sh --abrir [--classe pacote.Classe]   abre o programa (precisa de tela)
#
# Testes de tela (Swing) precisam de um display. Sem $DISPLAY, o script usa xvfb-run se existir
# (apt-get install -y xvfb); se não existir, roda em modo headless e avisa.
set -euo pipefail
cd "$(dirname "$0")/.."

SAIDA="build/teste"; PACOTE=""; SO_COMPILAR=0; ABRIR=0; CLASSE="app.Main"
while [ $# -gt 0 ]; do
  case "$1" in
    --so-compilar) SO_COMPILAR=1 ;;
    --abrir) ABRIR=1 ;;
    --saida) SAIDA="$2"; shift ;;
    --pacote) PACOTE="$2"; shift ;;
    --classe) CLASSE="$2"; shift ;;
    *) echo "Opção desconhecida: $1" >&2; exit 2 ;;
  esac
  shift
done

case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) SEP=";" ;; *) SEP=":" ;; esac
JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"; JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
command -v "$JAVAC" >/dev/null || { echo "javac não encontrado: instale um JDK 17+ ou defina JAVA_HOME." >&2; exit 1; }

M2="${HOME}/.m2/repository"
LIBS_LOCAIS="build/libs"
mkdir -p "$LIBS_LOCAIS"
ARTEFATOS=(
  "com/h2database/h2/2.2.224/h2-2.2.224.jar"
  "org/junit/jupiter/junit-jupiter-api/5.10.2/junit-jupiter-api-5.10.2.jar"
  "org/junit/jupiter/junit-jupiter-engine/5.10.2/junit-jupiter-engine-5.10.2.jar"
  "org/junit/jupiter/junit-jupiter-params/5.10.2/junit-jupiter-params-5.10.2.jar"
  "org/junit/platform/junit-platform-commons/1.10.2/junit-platform-commons-1.10.2.jar"
  "org/junit/platform/junit-platform-engine/1.10.2/junit-platform-engine-1.10.2.jar"
  "org/junit/platform/junit-platform-launcher/1.10.2/junit-platform-launcher-1.10.2.jar"
  "org/opentest4j/opentest4j/1.3.0/opentest4j-1.3.0.jar"
  "org/apiguardian/apiguardian-api/1.1.2/apiguardian-api-1.1.2.jar"
)
CP=""
for a in "${ARTEFATOS[@]}"; do
  jar="$M2/$a"
  if [ ! -f "$jar" ]; then
    jar="$LIBS_LOCAIS/$(basename "$a")"
    if [ ! -f "$jar" ]; then
      echo "Baixando $(basename "$a")..."
      curl -fsSL -o "$jar" "https://repo1.maven.org/maven2/$a"
    fi
  fi
  # no Git Bash (Windows) o java não entende caminhos /c/...: converte para C:\...
  [ "$SEP" = ";" ] && command -v cygpath >/dev/null && jar="$(cygpath -w "$jar")"
  CP="${CP:+$CP$SEP}$jar"
done

rm -rf "$SAIDA"; mkdir -p "$SAIDA/main" "$SAIDA/test"
find src/main/java -name '*.java' > "$SAIDA/main.txt"
"$JAVAC" -encoding UTF-8 -Xlint:none -d "$SAIDA/main" -cp "$CP" @"$SAIDA/main.txt" || { echo "ERRO DE COMPILACAO (main)" >&2; exit 1; }
cp -r src/main/resources/. "$SAIDA/main/"
echo "Compilacao OK"

if [ $ABRIR -eq 1 ]; then
  PROPS=(-Dfile.encoding=UTF-8)
  [ "$SAIDA" != "build/teste" ] && PROPS+=("-Dbanco.url=jdbc:h2:./$SAIDA/banco")
  exec "$JAVA" "${PROPS[@]}" -cp "$SAIDA/test$SEP$SAIDA/main$SEP$CP" "$CLASSE"
fi
[ $SO_COMPILAR -eq 1 ] && exit 0

{ find src/test/java -name '*.java'; echo scripts/RodarTestes.java; } > "$SAIDA/test.txt"
"$JAVAC" -encoding UTF-8 -Xlint:none -d "$SAIDA/test" -cp "$SAIDA/main$SEP$CP" @"$SAIDA/test.txt" || { echo "ERRO DE COMPILACAO (testes)" >&2; exit 1; }

RODAR=("$JAVA" -Dfile.encoding=UTF-8 -cp "$SAIDA/test$SEP$SAIDA/main$SEP$CP" RodarTestes)
[ -n "$PACOTE" ] && RODAR+=("$PACOTE")
if [ "$SEP" = ":" ] && [ -z "${DISPLAY:-}" ]; then
  if command -v xvfb-run >/dev/null; then
    exec xvfb-run -a "${RODAR[@]}"
  else
    echo "AVISO: sem display e sem xvfb-run; testes de tela rodam em modo headless e podem falhar." >&2
    RODAR=("${RODAR[0]}" -Djava.awt.headless=true "${RODAR[@]:1}")
  fi
fi
exec "${RODAR[@]}"
