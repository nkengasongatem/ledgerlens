# ledgerlens

This project uses Quarkus, the Supersonic Subatomic Java Framework.

If you want to learn more about Quarkus, please visit its website: <https://quarkus.io/>.

## AI Model Setup

This project supports two AI providers: **Ollama** (local, free) and **OpenAI** (cloud, requires API key).

---

### Option 1: Ollama (Local with Docker)

Prepare the Ollama container before running the app — the models take a while to download the first time.

**1. Create and start the Ollama container:**
```bash
docker run -d \
  --name ollama \
  --restart always \
  -p 11434:11434 \
  -v ollama:/root/.ollama \
  ollama/ollama
```

**2. Pull the required models:**
```bash
# Chat model
docker exec -it ollama ollama pull granite3.3

# Embedding model
docker exec -it ollama ollama pull granite-embedding:latest
```

**3. Verify both models are available:**
```bash
docker exec -it ollama ollama list
```

**4. In `application.properties`, ensure the following are set (already the default):**
```properties
quarkus.langchain4j.ollama.devservices.enabled=false
quarkus.langchain4j.ollama.base-url=http://localhost:11434
quarkus.langchain4j.ollama.chat-model.model-id=granite3.3
quarkus.langchain4j.ollama.embedding-model.model-id=granite-embedding:latest
quarkus.langchain4j.pgvector.dimension=384

# Comment out the OpenAI lines
#quarkus.langchain4j.openai.chat-model.model-name=gpt-4o-mini
#quarkus.langchain4j.openai.embedding-model.model-name=text-embedding-3-small
#quarkus.langchain4j.openai.api-key=${OPENAI_API_KEY}
```

> ⚠️ If you are on Apple Silicon (M1/M2/M3), this option is not recommended. The llama runner
> will crash inside Docker due to emulation limitations. Use Option 2 instead.

---

### Option 2: Ollama (Native on macOS — Recommended for Apple Silicon)

Running Ollama natively on macOS leverages Metal GPU acceleration on Apple Silicon, making it significantly faster and more stable than the Docker option.

**1. Install Ollama natively:**
```bash
brew install ollama
```
Or download directly from https://ollama.com/download/mac

**2. Start Ollama:**
```bash
ollama serve
```

**3. Pull the required models:**
```bash
# Chat model
ollama pull granite3.3

# Embedding model
ollama pull granite-embedding:latest
```

**4. Verify both models are available:**
```bash
ollama list
```

**5. In `application.properties`, ensure the following are set (already the default):**
```properties
quarkus.langchain4j.ollama.devservices.enabled=false
quarkus.langchain4j.ollama.base-url=http://localhost:11434
quarkus.langchain4j.ollama.chat-model.model-id=granite3.3
quarkus.langchain4j.ollama.embedding-model.model-id=granite-embedding:latest
quarkus.langchain4j.pgvector.dimension=384

# Comment out the OpenAI lines
#quarkus.langchain4j.openai.chat-model.model-name=gpt-4o-mini
#quarkus.langchain4j.openai.embedding-model.model-name=text-embedding-3-small
#quarkus.langchain4j.openai.api-key=${OPENAI_API_KEY}
```

---

### Option 3: OpenAI (Cloud)

**1. Add your OpenAI API key as an environment variable:**
```bash
export OPENAI_API_KEY=sk-...
```

**2. In `application.properties`, swap the active config:**
```properties
# Comment out the Ollama lines
#quarkus.langchain4j.ollama.devservices.enabled=false
#quarkus.langchain4j.ollama.base-url=http://localhost:11434
#quarkus.langchain4j.ollama.chat-model.model-id=granite3.3
#quarkus.langchain4j.ollama.embedding-model.model-id=granite-embedding:latest

# Uncomment the OpenAI lines
quarkus.langchain4j.openai.chat-model.model-name=gpt-4o-mini
quarkus.langchain4j.openai.embedding-model.model-name=text-embedding-3-small
quarkus.langchain4j.openai.api-key=${OPENAI_API_KEY}

# Update dimension to match OpenAI's text-embedding-3-small output
quarkus.langchain4j.pgvector.dimension=1536
```

> ⚠️ Note: when switching providers, the pgvector dimension must match the embedding model.
> Ollama `granite-embedding` uses **384**, OpenAI `text-embedding-3-small` uses **1536**.
> If you switch after already ingesting documents, you'll need to clear and re-ingest your vector store.

---

### Docling (Document Parsing)

Docling is used to parse PDF invoices into clean text before ingestion into the vector store. It must be running before you start the app.

**1. Create and start the Docling container:**
```bash
docker run -d \
  --name docling \
  --restart always \
  -p 5001:5001 \
  ghcr.io/docling-project/docling-serve:v1.14.3
```

**2. Wait for it to be ready** — Docling loads OCR models on startup which takes a minute. Verify it is healthy:
```bash
curl http://localhost:5001/health
```

**3. In `application.properties`, ensure the following are set (already the default):**
```properties
quarkus.docling.devservices.enabled=false
quarkus.docling.base-url=http://localhost:5001
```

> ℹ️ Without Docling running, the app will fail at startup as it attempts to parse and ingest documents into the vector store on launch.

## Running the application in dev mode

You can run your application in dev mode that enables live coding using:

```shell script
./mvnw quarkus:dev
```

> **_NOTE:_**  Quarkus now ships with a Dev UI, which is available in dev mode only at <http://localhost:8080/q/dev/>.

## Packaging and running the application

The application can be packaged using:

```shell script
./mvnw package
```

It produces the `quarkus-run.jar` file in the `target/quarkus-app/` directory.
Be aware that it’s not an _über-jar_ as the dependencies are copied into the `target/quarkus-app/lib/` directory.

The application is now runnable using `java -jar target/quarkus-app/quarkus-run.jar`.

If you want to build an _über-jar_, execute the following command:

```shell script
./mvnw package -Dquarkus.package.jar.type=uber-jar
```

The application, packaged as an _über-jar_, is now runnable using `java -jar target/*-runner.jar`.

## Creating a native executable

You can create a native executable using:

```shell script
./mvnw package -Dnative
```

Or, if you don't have GraalVM installed, you can run the native executable build in a container using:

```shell script
./mvnw package -Dnative -Dquarkus.native.container-build=true
```

You can then execute your native executable with: `./target/ledgerlens-1.0.0-SNAPSHOT-runner`

If you want to learn more about building native executables, please consult <https://quarkus.io/guides/maven-tooling>.

## Related Guides

- REST Jackson ([guide](https://quarkus.io/guides/rest#json-serialisation)): Jackson serialization support for Quarkus REST. This extension is not compatible with the quarkus-resteasy extension, or any of the extensions that depend on it
- SmallRye Health ([guide](https://quarkus.io/guides/smallrye-health)): Monitor service health
- SmallRye Metrics ([guide](https://quarkus.io/guides/smallrye-metrics)): Expose metrics for your services
- LangChain4j pgvector embedding store ([guide](https://docs.quarkiverse.io/quarkus-langchain4j/dev/index.html)): Provides the pgvector Embedding store for Quarkus LangChain4j
- LangChain4j Ollama ([guide](https://docs.quarkiverse.io/quarkus-langchain4j/dev/guide-ollama.html)): Provides the basic integration of Ollama with LangChain4j

## Provided Code

### REST

Easily start your REST Web Services

[Related guide section...](https://quarkus.io/guides/getting-started-reactive#reactive-jax-rs-resources)

### SmallRye Health

Monitor your application's health using SmallRye Health

[Related guide section...](https://quarkus.io/guides/smallrye-health)
