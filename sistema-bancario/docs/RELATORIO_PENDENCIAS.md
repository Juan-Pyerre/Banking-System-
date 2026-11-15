# Relatório: o que foi feito e o que ainda falta

Estado do projeto **JY Bank** na entrega desta etapa.

## 1. O que está pronto

**Fluxo e perfis (novo)**
- Tela inicial para escolher **Cliente** ou **Administrador**.
- **Cliente:** introdução (conta corrente, poupança, segurança, o que dá para fazer) → escolha entre abrir conta ou entrar → formulário de abertura (nome completo, tipo, saldo inicial, PIN e senha de transação com confirmação) → tela "conta criada" com o número da conta e botão "Entrar agora".
- **Administrador:** acesso com senha. Primeiro acesso define a senha (hash PBKDF2 com salt, gravada no banco); 5 erros seguidos bloqueiam por 30 s; troca de senha em Configurações.
- **Área do administrador** reorganizada em menu lateral com 7 seções (Visão geral, Clientes e contas, Alertas e segurança, Simulação, Importar, Rendimento, Configurações). Cadastro de cliente e de conta em janelas próprias; as ações (extrato, bloquear, desbloquear, encerrar) só habilitam quando fazem sentido e uma linha explica o motivo.
- **Tema claro e escuro** em todas as janelas, com troca na hora e preferência salva no banco.
- Conta do cliente ganhou a aba **Minhas contas** (várias contas por cliente, saldo consolidado, abrir outra conta).

**Mensagens específicas (nada genérico)**
- Saldo insuficiente: saldo, cheque especial, tarifa, quanto falta e o maior valor possível.
- Limite diário: quanto já foi sacado, quanto resta e a alternativa (transferência).
- PIN: quantas tentativas restam, aviso de "última tentativa" e bloqueio com o próximo passo.
- Duplicidade: o que foi duplicado e em quantos segundos repetir. Valor alto: mensagens diferentes para "sem senha" e "senha errada".
- Encerrar conta, estorno, filtros de extrato (datas/valores invertidos), cadastro (PIN/senha) e planejamento (limites, metas, lembretes) com explicação e saída.
- Comprovantes de sucesso com novo saldo, tarifa cobrada e quanto ainda pode sacar hoje.
- Notificações do sistema (saldo baixo/cheque especial, fraude, bloqueio, limites, metas, lembretes) com números.

**Base técnica:** 44 testes automatizados passando (concorrência, deadlock, JDBC/rollback, estorno, segurança, arquivos, agendamento, senha do admin, mensagens e montagem das telas nos dois temas). Capturas de todas as telas feitas na janela real, nos dois temas.

## 2. O que ainda falta (por prioridade)

### Alta
1. **Gerar e testar o `.exe` com esta versão.** O `gerar-exe.ps1` não foi executado depois das mudanças desta etapa. Os mesmos passos foram validados em Linux em etapa anterior, mas o `.exe` em Windows nunca foi rodado por mim. Rodar `gerar-exe.bat` e conferir ícone, fonte e abertura.
2. **Teste de ponta a ponta com mouse e teclado.** Foram testadas a montagem das telas, os serviços e a renderização, mas não os cliques reais: criar conta pela tela, entrar, operar, trocar de tema com uma conta aberta, diálogos de cliente/conta, estorno pela tabela. É o que mais pode revelar defeitos que ainda não vi.
3. **Modo `--console` ignora os perfis.** O menu de texto antigo dá acesso total sem senha de administrador. Decidir: remover, proteger com a senha ou documentar como ferramenta de desenvolvimento.
4. **Não existe recuperação da senha do administrador.** Se esquecer, é preciso apagar a pasta de dados (ou o registro `admin.hash` da tabela `configuracao`). Decidir se isso basta ou se deve haver um procedimento de recuperação.

### Média
5. **Dados só em memória** (já eram pendência): lembretes, limites de gasto, objetivos, transferências agendadas e a proteção contra duplicidade se perdem ao fechar o programa. Passar para o banco.
6. **Acabamento visual:** em Configurações a tabela de parâmetros corta a coluna "Para que serve" e há um vão entre os cartões da esquerda; na Simulação alguns botões ficam apertados em janela menor; mensagens longas de alerta ficam cortadas na tabela (falta dica ao passar o mouse ou quebra de linha); a tela inicial não usa o logo grande.
7. **Sessão do cliente sem expiração:** a conta aberta não fecha sozinha por inatividade.
8. **Mensagens ainda genéricas em pontos periféricos:** importação de CSV, falhas de gravação em disco/banco na simulação, erros de agendamento e o modo texto.
9. **Decisão de regra:** o administrador vê e estorna o extrato de qualquer conta sem o PIN do cliente (por desenho). Confirmar se é o desejado ou se estornos do admin devem pedir confirmação extra/registro de quem fez.

### Baixa
10. **Identidade visual:** o logo veio de uma imagem pequena (cerca de 190 px de largura). Com um SVG ou PNG grande fica mais nítido. A fonte é Roboto (Inter não foi usada por ser OTF); trocar se houver arquivo TTF da fonte da marca.
11. **Acessibilidade e teclado:** ordem de tabulação, foco inicial em todas as telas e atalhos (Enter já funciona nos formulários de acesso).
12. **Testes automatizados de interação** (cliques) não existem; só de montagem.
13. Lista de informações a agregar: a mensagem original citava "essas informações que gostaria de agregar", mas só chegou o item **mensagens inteligentes**. Se havia mais itens, ainda não foram recebidos.

## 3. Como verificar rapidamente
1. `mvn test` (ou a suíte do VS Code): 44 testes.
2. Abrir o programa → Cliente → ler a introdução → abrir uma conta → entrar.
3. Voltar ao início → Administrador → definir a senha → Clientes e contas → bloquear a conta criada → tentar entrar como cliente e ler a mensagem.
4. Alternar o tema pelo botão do cabeçalho com uma janela de conta aberta.
