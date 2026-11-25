# Combinados do grupo

## Antes de começar
- Configure sua autoria (o e-mail precisa ser o mesmo da sua conta do GitHub):
  git config --global user.name "Seu Nome"
  git config --global user.email "seu-email@exemplo.com"
- Baixe os 3 .jar listados em libs/LEIAME.txt para a pasta libs/ (não commite os .jar).
- Rode ./test.sh: precisa terminar com OK.

## Fluxo de trabalho
1. Atualize a main: git checkout main && git pull
2. Crie uma branch por tarefa: git checkout -b rn01-id-comprador
3. Siga o ciclo TDD, com um commit por etapa:
   - test:     teste novo, que FALHA (vermelho)
   - feat:/fix: o mínimo para o teste passar (verde)
   - refactor: melhora o código SEM mudar comportamento e SEM mexer nos testes
4. Rode ./test.sh antes de todo push (o ContratoApiTest precisa passar SEMPRE).
5. Abra um pull request para a main; outra dupla revisa antes do merge.

## Mensagens de commit
- test: | feat: | fix: | refactor: | docs: | chore:
- Diga qual regra o commit atende, por exemplo:
  test: RN-01 rejeita id com letra maiúscula

## Programação em par
- Alternem quem é o autor: um escreve o teste, o outro faz passar.
- Indique o par na última linha da mensagem do commit:
  Co-authored-by: Nome <email-do-github>

## Regras que NÃO podem ser quebradas
- Cada integrante precisa ter commits próprios de test:, feat:/fix: e refactor:.

