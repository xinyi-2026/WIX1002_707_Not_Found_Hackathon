
# Stage 1: Compile Java source code
FROM eclipse-temurin:25-jdk AS build

WORKDIR /app

COPY src ./src

RUN mkdir -p out \
    && find src -name "*.java" > sources.txt \
    && javac --add-modules jdk.httpserver -encoding UTF-8 -d out @sources.txt


# Stage 2: Run SmartBite backend
FROM eclipse-temurin:25-jdk

# Store application data in the persistent disk directory
WORKDIR /var/data

COPY --from=build /app/out /app/out

# Copy existing TXT files as initial data
COPY *.txt /app/seed/

EXPOSE 8080

# Initialize missing data files, then start Java backend
CMD ["sh", "-c", "for f in /app/seed/*.txt; do target=\"/var/data/$(basename \"$f\")\"; if [ ! -f \"$target\" ]; then cp \"$f\" \"$target\"; fi; done; exec java --add-modules jdk.httpserver -cp /app/out model.Main"]
