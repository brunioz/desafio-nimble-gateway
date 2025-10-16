# Desafio Nimble - Gateway de Pagamentos

Aplicação Spring Boot que implementa um gateway de pagamentos simplificado.

## Tecnologias
- Java 17
- Spring Boot 3.3 (Web, Data JPA, Security, Validation)
- PostgreSQL
- JWT (jjwt)
- Springdoc OpenAPI (Swagger UI)
- Docker/Docker Compose

## Configuração
Variáveis principais (via ambiente ou `application.yml`):
- `DB_URL` (default: `jdbc:postgresql://localhost:5432/nimble`)
- `DB_USER` (default: `postgres`)
- `DB_PASSWORD` (default: `postgres`)
- `JWT_SECRET` (Base64, default já definido)
- `JWT_EXPIRATION_SECONDS` (default: `86400`)

## Executar localmente
1. Configure um Postgres local ou use Docker Compose.
2. Compile: `mvn -DskipTests package`
3. Rode: `mvn spring-boot:run`

## Docker
1. Gere o jar: `mvn -DskipTests package`
2. Suba via Compose: `docker-compose up --build`

## Endpoints principais

Autenticação e Usuários
- `POST /api/users/register` (public)
  - body: `{ name, cpf, email, password }`
  - retorno: `{ token, userId, name, cpf, email, balance }`
- `POST /api/auth/login` (public)
  - body: `{ cpfOrEmail, password }`
  - retorno: `{ token, userId, name, cpf, email, balance }`
- `POST /api/users/deposit` (auth)
  - body: `{ amount }` (positivo)
  - integra autorizador externo antes de creditar saldo

Cobranças (necessita `Authorization: Bearer <token>`)
- `POST /api/charges`
  - body: `{ recipientCpf, amount, description? }`
- `GET /api/charges/sent?status=PENDING|PAID|CANCELLED`
- `GET /api/charges/received?status=PENDING|PAID|CANCELLED`
- `POST /api/charges/{id}/pay`
  - body: `{ method: BALANCE|CREDIT_CARD, card? }`
  - `BALANCE`: debita pagador e credita destinatário
  - `CREDIT_CARD`: consulta autorizador externo e credita destinatário se aprovado
  - Exemplo com cartão:
    ```json
    {
      "method": "CREDIT_CARD",
      "card": {
        "number": "4111111111111111",
        "expiration": "12/29",
        "cvv": "123"
      }
    }
    ```
    Regras:
    - `number`: 12–19 dígitos (somente números)
    - `expiration`: formato `MM/YY`
    - `cvv`: 3–4 dígitos
    - Se `method = CREDIT_CARD`, o objeto `card` é obrigatório.
- `POST /api/charges/{id}/cancel`
  - `PENDING`: apenas muda para cancelado
  - `PAID` + `BALANCE`: estorna (credita pagador e debita destinatário)
  - `PAID` + `CREDIT_CARD`: consulta autorizador; se aprovado, debita destinatário

## Swagger
- `http://localhost:8080/swagger-ui.html`

## Observações sobre o projeto
- CPF é validado (dígitos verificadores), e login aceita CPF ou e-mail.
- Senhas são armazenadas com BCrypt.
- Autorizador externo: `GET` em `https://zsy6tx7aql.execute-api.saeast-1.amazonaws.com/authorizer`.
  - Interpretação de resposta:
    - JSON: usa o booleano `authorized` (`{"authorized": true|false}`)
    - JSON com `status`: aceita `authorized`/`approved`, nega `denied`/`unauthorized`
    - Texto puro: tokens exatos (case-insensitive) `authorized`/`approved`/`true` aprovam; `denied`/`unauthorized`/`false` negam
    - Respostas não-2xx, corpo nulo ou formatos não reconhecidos => negado
  - Os dados do cartão são validados no backend e exigidos para `CREDIT_CARD`.

  ## O que foi feito com IA?
  - Ajuda com configuração do JWT, como surgiram muitos erros por ter pego de um projeto paralelo meu, contei com ajuda para tirar dúvidas sobre a implementação.
  - Ajuda para montar o README, como pode ver ele apesar de ele estar simples, está bem completo, então fui criando junto com o mesmo.
  - Ajustes de CSS, css acho que é um problema para todos (kkkkkk), então tirei algumas duvidas com o chatgpt.
  - Alguns poucos erros gerais que contei com algum auxilio de documentação/IA.

  ## Observação importante 
  - Porque não foi feito gitflow ou até mesmo um versionamento por etapas? 
    R: Como eu tinha uma estrutura que fiz de outro desafio a um tempo atrás, já tinha algumas configurações criadas e alterei algumas coisas e implementei outras, então achei num modo geral que não seria necessário um gitflow, em visto que o desafio é bem simples e não tem muitas etapas.
  - Caso queira testar a aplicação no front, só utilizar o localhost 8080 padrão.
