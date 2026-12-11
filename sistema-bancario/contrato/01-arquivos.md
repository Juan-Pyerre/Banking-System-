# 01 — Arquivos de cada agente e regras gerais (contrato 0.1.0)

Caminhos relativos a `sistema-bancario/`. `src/main/java` = **M**, `src/test/java` = **T**.

## Design (`jybank-design`)
- **M** `gui/ds/**` (pacote novo, todo dele)
- **M** `gui/Ui.java`, `gui/Temas.java`, `gui/Marca.java`, `gui/IconeMarca.java`, `gui/PainelGradiente.java`,
  `gui/AbaUI.java`, `gui/CaixaUI.java`, `gui/BarraRolagemUI.java`, `gui/BarraRenderer.java`, `gui/Toast.java`,
  `gui/ObservadorToast.java`, `gui/Dialogo.java`, `gui/CartaoInfo.java`, `gui/CartaoPerfil.java`,
  `gui/CartaoSimples.java`, `gui/GraficoSaldos.java`
- `src/main/resources/` **exceto** `schema.sql` (fontes, imagens, ícone)
- **T** `gui/ds/**`

## Front Desktop (`jybank-front`)
- **M** `gui/TelaInicio.java`, `gui/TelaUsuario.java`, `gui/TelaAdmin.java`, `gui/TelaAdminLogin.java`,
  `gui/JanelaPrincipal.java`, `gui/JanelaConta.java`, `gui/JanelaExtrato.java`, `gui/Janelas.java`,
  `gui/JyBank.java`, `gui/Reconstruivel.java`, `gui/Atualizavel.java`, `gui/Secao*.java`, `gui/Painel*.java`
  (menos `PainelGradiente.java`, que é do Design)
- Novos: `gui/PainelInicio.java`, `gui/PainelPix.java`, `gui/PainelCartoes.java`, `gui/DialogoComprovante.java`,
  `gui/MonitorInatividade.java` (outros arquivos novos em `gui/` só com prefixo `Painel`, `Secao`, `Tela`,
  `Janela` ou `Dialogo`, e avisando no relatório)
- **T** `gui/TelasTest.java` e novos testes em **T** `gui/` (não em `gui/ds` nem `gui/mobile`)

## App mobile (`jybank-app`)
- **M** `gui/mobile/**` (pacote novo, todo dele)
- **T** `gui/mobile/**`

## Back (`jybank-back`)
- **M** `domain/**`, `servico/**`, `persistence/**`, `planejamento/**`, `seguranca/**`, `notificacao/**`,
  `arquivo/**`, `config/**`, `util/**`, `simulacao/**`, `app/**`
- `src/main/resources/schema.sql`, `operacoes_exemplo.csv`
- **T** tudo que não é `gui/**`

## Gerente (Opus)
- `DECISOES.md`, `contrato/**`, `README.md`, `docs/**`, `scripts/**`, `pom.xml`, `gerar-exe.*`, `.gitignore`

## Regras para todos
1. **Só edite os seus arquivos.** Se precisar de algo num arquivo alheio, peça ao gerente (SendMessage) com o
   trecho exato que você precisa.
2. **Nada de commit, push, branch ou `git checkout`/`git restore`/`git stash`** (os 4 trabalham na mesma pasta).
3. **Compile e teste na sua pasta**, nunca na padrão:
   `powershell -ExecutionPolicy Bypass -File scripts\testar.ps1 -Saida build\<agente>` (ex.: `build\back`).
   `-SoCompilar` só compila; `-Pacote servico` roda só um pacote; `-Abrir` abre o programa com banco próprio
   dentro da sua pasta; `-Abrir -Classe pacote.Classe` roda outro `main` (ex.: gerador de prévias).
4. **Não deixe o projeto sem compilar.** Faça mudanças em passos que compilam. Se a compilação quebrar num arquivo
   que não é seu, não mexa nele: trabalhe em outra parte e, se durar mais de ~10 min, avise o gerente.
5. Java 17, sem bibliotecas novas, textos em português do Brasil com acentos (arquivos em UTF-8).
6. Mensagens ao usuário específicas, com números e próximo passo (Q12).
7. Comandos longos (> 2 min) em segundo plano.
8. Prévias visuais (PNG) para conferir o próprio trabalho: grave em `build\<agente>\previas\`, nunca em `docs/`.
   As capturas oficiais em `docs/telas/` são do gerente.
