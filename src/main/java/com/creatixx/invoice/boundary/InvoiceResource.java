package com.creatixx.invoice.boundary;

import java.io.IOException;

import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;

import com.creatixx.invoice.control.DocumentAssistant;
import com.creatixx.invoice.entity.InvoiceData;

import ai.docling.core.DoclingDocument;
import ai.docling.serve.api.convert.request.options.OutputFormat;
import ai.docling.serve.api.convert.response.InBodyConvertDocumentResponse;
import io.quarkiverse.docling.runtime.client.DoclingService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/invoices")
@Consumes(MediaType.MULTIPART_FORM_DATA)
@Produces(MediaType.APPLICATION_JSON)
public class InvoiceResource {

    @Inject
    DoclingService doclingService;

    @Inject 
    DocumentAssistant assistant;

    @POST
    @Path("/convert")
    public Response convert(@RestForm("file") FileUpload file) {
        if (file == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Error: No file uploaded for conversion.")
                    .build();
        }

        try {
            var result = doclingService.convertFile(file.uploadedFile(), OutputFormat.JSON);
            if (result instanceof InBodyConvertDocumentResponse inBodyResult) {
                return Response.ok(inBodyResult.getDocument().getJsonContent()).build();
            }
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Unexpected response type: " + result.getResponseType()).build();
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Failed to convert file: " + e.getMessage())
                    .build();
        }
    }

    @POST
    @Path("/extract")
    public Response extract(@RestForm("file") FileUpload file) {
        if (file == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Error: No file uploaded for extraction.")
                    .build();
        }

        try {
            var response = doclingService.convertFile(file.uploadedFile(), OutputFormat.JSON);
            if (response instanceof InBodyConvertDocumentResponse inBodyResult) {
                DoclingDocument jsonContent = inBodyResult.getDocument().getJsonContent();
                InvoiceData invoiceData = assistant.extract(jsonContent);
                return Response.ok(invoiceData).build();
            } else {
                return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Unexpected response type").build();
            }
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Failed to process file: " + e.getMessage())
                    .build();
        }
    }
}
