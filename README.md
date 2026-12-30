# Gerenciador de clientes

Este projeto é uma aplicação de demonstração utilizando a arquitetura MVC (Model-View-Controller) com Spring Boot 4, Java 17 e PostgreSQL. A aplicação permite gerenciar um cadastro de clientes, com funcionalidades de adicionar, listar, editar e deletar clientes.

## Tecnologias Utilizadas

- **Java 17**: Linguagem de programação utilizada para desenvolver a aplicação.
- **Spring Boot 4**: Framework utilizado para simplificar o desenvolvimento de aplicações Java.
- **Spring Data JPA**: Utilizado para interagir com o banco de dados.
- **Thymeleaf**: Template engine para renderizar as views.
- **PostgreSQL**: Banco de dados relacional utilizado para armazenar os dados.
- **Maven**: Ferramenta de automação de build utilizada para gerenciar dependências e executar a aplicação.

## Configuração do Banco de Dados

Configure o PostgreSQL em um ambiente isolado e forneça as variáveis `GERENCIADOR_DB_URL`, `GERENCIADOR_DB_USERNAME` e `GERENCIADOR_DB_PASSWORD` por meio do ambiente de execução ou de um gerenciador de segredos. Não registre valores reais no Git. A URL deve usar TLS quando necessário. Não há valor padrão para as credenciais.

## Inicialização do Projeto

Pré-requisitos
- **Java 17**
- **Maven**
- **PostgreSQL**

## Passos para inicializar o projeto

1. Clone este repositório para a sua máquina local:

```
git clone https://github.com/Fernandak/gerenciador.git
```
   
 
2. Configure o banco de dados

Forneça as três variáveis descritas acima. Para testes, a aplicação utiliza H2 exclusivamente no escopo de teste, com valores sintéticos. O PostgreSQL continua sendo o banco de execução da aplicação.

3. Compile e execute a aplicação
Use o Maven para compilar e executar a aplicação:

```
mvn clean package
java -jar target/cliente-0.0.1-SNAPSHOT.jar
```

Ou use o comando abaixo para iniciar a aplicação diretamente com o Maven:

```
mvn spring-boot:run
```

## Acessando a Aplicação

Uma vez que a aplicação está em execução, você pode acessá-la através do navegador. Por padrão, a aplicação estará disponível na porta 8080.

- **Listar Clientes: http://localhost:8080/clientes**
- **Adicionar Novo Cliente: http://localhost:8080/clientes/novo**
- **Editar Cliente: http://localhost:8080/clientes/{id}/editar (substitua {id} pelo ID do cliente que deseja editar)**
- **Deletar Cliente:** utilize o botão de exclusão da listagem, que envia POST com CSRF. GET não exclui registros.


> [!IMPORTANT]
> Contribuições são bem vindas.

## Segurança de configuração

Caso algum material anteriormente versionado tenha sido utilizado, a pessoa responsável deve revogá-lo ou rotacioná-lo antes de executar a aplicação. O histórico Git não é reescrito. O diretório `target/` é gerado pelo Maven e não deve ser versionado. `mvn clean test` executa testes com banco H2 descartável; a validação de compatibilidade com PostgreSQL é uma atividade separada (GE-04/GE-07).


## Versioned database schema (proposed)

See [ADR 0001](docs/adr/0001-versioned-database-schema.md) for Flyway adoption, existing-schema review and rollback. New databases are migrated before JPA validation; automatic baseline and clean are disabled. Existing databases require human-reviewed schema comparison and a verified backup before adoption.

## Segurança MVC e arquitetura (proposta)

[Arquitetura e validação integrada](docs/architecture.md) · [Baseline MVC](docs/mvc-security-baseline.md). A interface continua anônima, sem autorização por identidade; não expor como serviço de produção.

[Modernização e inventário de dependências](docs/dependency-modernization.md).


## Segurança e rotação de credenciais

- As credenciais do banco vêm somente das variáveis
  `GERENCIADOR_DB_URL`, `GERENCIADOR_DB_USERNAME` e
  `GERENCIADOR_DB_PASSWORD`, sem valor padrão no código.
- `.env.example` traz apenas valores sintéticos de exemplo; arquivos
  `.env` reais ficam fora do Git pelo `.gitignore`.
- Se uma credencial real já foi exposta em qualquer lugar, trate-a
  como comprometida: rotacione a senha no PostgreSQL, atualize o
  ambiente e só então considere o incidente encerrado. Remover do
  arquivo não apaga o histórico do Git.
