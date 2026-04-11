package com.creatixx.invoice.control;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import ai.docling.serve.api.convert.request.options.OutputFormat;
import ai.docling.serve.api.convert.response.InBodyConvertDocumentResponse;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import static dev.langchain4j.data.document.splitter.DocumentSplitters.recursive;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import io.quarkiverse.docling.runtime.client.DoclingService;
import io.quarkus.logging.Log;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

/**
 * Service responsible for ingesting documents into the vector embedding store at application startup.
 * 
 * <p>This service automatically loads documents from a configured directory, splits them into
 * smaller chunks, generates embeddings using the configured embedding model, and stores them
 * in the vector database. This process occurs once during application startup to ensure the
 * AI assistant has access to the document knowledge base.</p>
 * 
 * <p>The document splitting strategy uses recursive chunking with a chunk size of 100 tokens
 * and an overlap of 25 tokens to maintain context continuity between chunks.</p>
 * 
 * @author atem.nkengasong
 * @version 1.0.0
 */
@ApplicationScoped
public class DocumentIngestionService {

    @Inject
    DoclingService doclingService;

    /**
     * Ingests documents from the file system into the embedding store during application startup.
     * 
     * <p>This method is automatically triggered when the application starts via the CDI
     * {@code @Observes} mechanism. It performs the following steps:</p>
     * <ol>
     *   <li>Clears the existing embedding store (for demo purposes)</li>
     *   <li>Loads all documents recursively from the configured directory</li>
     *   <li>Splits documents into smaller chunks with overlap</li>
     *   <li>Generates vector embeddings for each chunk</li>
     *   <li>Stores the embeddings in the vector database</li>
     * </ol>
     * 
     * <p><strong>Note:</strong> The store is cleared on each startup for demonstration purposes.
     * In production, you may want to remove this behavior to preserve existing embeddings.</p>
     * 
     * @param startupEvent the startup event that triggers this method
     * @param embeddingStore the embedding store where document vectors will be stored
     * @param embeddingModel the model used to generate embeddings from document chunks
     * @param documents the file system path containing documents to ingest, configured via
     *                  the {@code rag.location} property
     */
    public void ingest(@Observes StartupEvent startupEvent, EmbeddingStore<TextSegment> embeddingStore,
        EmbeddingModel embeddingModel, @ConfigProperty(name = "rag.location") Path documents) {
        Log.info("Documents ingestion started...");

        embeddingStore.removeAll(); // cleanup the store to start fresh (just for demo purposes)

        List<Document> list = loadDocuments(documents);
        EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .documentSplitter(recursive(100, 25))
                .build();
        ingestor.ingest(list);
        Log.info("Documents ingested successfully");
    }

    private List<Document> loadDocuments(Path directory) {
        List<Document> list = new ArrayList<>();
        try (var paths = Files.walk(directory)) {
            paths.filter(Files::isRegularFile)
                 .forEach(file -> {
                     try {
                         Log.infof("Ingestion started for %s", file.getFileName());
                         var response = doclingService.convertFile(file, OutputFormat.MARKDOWN);
                         if (response instanceof InBodyConvertDocumentResponse inBody) {
                            String markdown = inBody.getDocument().getMarkdownContent();
                            list.add(Document.from(markdown, Metadata.from("file_name", file.getFileName().toString())));
                         } else {
                            Log.warnf("Unexpected response type for %s: %s", file, response.getResponseType());
                         }
                     } catch (IOException e) {
                         Log.errorf("Failed to convert %s: %s", file, e.getMessage());
                     }
                 });
        } catch (IOException e) {
            Log.error("Failed to walk documents directory", e);
        }
        return list;
    }
}