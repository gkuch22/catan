FROM gradle:8.14-jdk21-jammy

USER root

RUN apt-get update && apt-get install -y ca-certificates

WORKDIR /app

COPY . .

CMD ["gradle", "bootRun", "--no-daemon"]