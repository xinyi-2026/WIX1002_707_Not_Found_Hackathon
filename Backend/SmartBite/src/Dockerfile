
FROM eclipse-temurin:25-jdk

WORKDIR /app

COPY . .

RUN mkdir -p build/classes \
    && find src -name "*.java" -print0 | xargs -0 javac -d build/classes

CMD ["sh", "-c", "java -cp build/classes model.Main"]
