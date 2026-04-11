package com.creatixx.invoice.control;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/**
 * This component enables retrieval of contextually relevant documents from the embedding 
 * store to augment the language model's responses. It configures a RetrievalAugmentor that
 * uses an EmbeddingStoreContentRetriever to fetch relevant documents based on the 
 * embeddings of the input query. The maxResults parameter limits the number of retrieved 
 * documents to 3 for efficiency.
 */
public class DocumentRetrievalAugmentor {

    @Produces
    @ApplicationScoped
    public RetrievalAugmentor create(EmbeddingStore<TextSegment> store, EmbeddingModel model) {
        var contentRetriever = EmbeddingStoreContentRetriever.builder()
                .embeddingModel(model)
                .embeddingStore(store)
                .maxResults(3)
                .build();

        return DefaultRetrievalAugmentor.builder()
                .contentRetriever(contentRetriever)
                .build();
    }
}
