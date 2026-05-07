FROM gradle:8.14-jdk21-jammy

WORKDIR /app

COPY . .

CMD ["gradle", "bootRun", "--no-daemon"]