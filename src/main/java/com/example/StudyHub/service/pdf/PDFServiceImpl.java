
package com.example.StudyHub.service.pdf;

import com.example.StudyHub.entity.PDF;
import com.example.StudyHub.entity.PDFS;
import com.example.StudyHub.entity.PDFSSubject;
import com.example.StudyHub.entity.Subject;
import com.example.StudyHub.model.PDFModel;
import com.example.StudyHub.repository.PDFRepository;
import com.example.StudyHub.repository.PDFSRepository;
import com.example.StudyHub.repository.PDFSSubjectRepository;
import com.example.StudyHub.repository.SubjectRepository;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PDFServiceImpl implements PDFServiceLayer {

    private final SubjectRepository subjectRepo;
    private final PDFSRepository pdfsRepo;
    private final PDFRepository pdfRepo;
    private final PDFSSubjectRepository pdfssRepo;

    public PDFServiceImpl(
            SubjectRepository subjectRepo,
            PDFSRepository pdfsRepo,
            PDFRepository pdfRepo,
            PDFSSubjectRepository pdfssRepo
    ) {
        this.subjectRepo = subjectRepo;
        this.pdfRepo = pdfRepo;
        this.pdfsRepo = pdfsRepo;
        this.pdfssRepo = pdfssRepo;
    }

    // Upload PDF
    @Override
    @Transactional
    public PDFModel createPDFSAndPDF(
            Long subjectId,
            String name,
            MultipartFile pdf
    ) {

        if (pdf == null || pdf.isEmpty()) {
            throw new IllegalArgumentException("PDF file is empty");
        }

        if (!pdf.getOriginalFilename().toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Only PDF files are allowed");
        }

        Subject existingSubject = subjectRepo.findById(subjectId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Subject not found: " + subjectId
                        )
                );

        try {

            PDFSSubject existingPDFSSubject =
                    pdfssRepo.findBySubjectId(subjectId);

            PDFS pdfs;

            if (existingPDFSSubject == null) {

                pdfs = pdfsRepo.save(new PDFS());

                PDFSSubject mapping = PDFSSubject.builder()
                        .pdfs(pdfs)
                        .subject(existingSubject)
                        .build();

                pdfssRepo.save(mapping);

            } else {
                pdfs = existingPDFSSubject.getPdfs();
            }

            PDF creatingPdf = PDF.builder()
                    .name(name)
                    .data(pdf.getBytes())
                    .pDFS(pdfs)
                    .build();

            PDF savedPdf = pdfRepo.save(creatingPdf);

            return PDFModel.builder()
                    .id(savedPdf.getId())
                    .name(savedPdf.getName())
                    .build();

        } catch (IOException e) {
            throw new RuntimeException(
                    "Failed to read PDF file bytes", e
            );
        }
    }

    // Get PDF list
    @Override
    @Transactional(readOnly = true)
    public List<PDFModel> getPDFModel(Long subjectId) {

        PDFSSubject pdfsSubject =
                pdfssRepo.findBySubjectId(subjectId);

        if (pdfsSubject == null ||
                pdfsSubject.getPdfs() == null ||
                pdfsSubject.getPdfs().getPdfs() == null) {

            return List.of();
        }

        List<PDFModel> pdfModels = new ArrayList<>();

        for (PDF pdf : pdfsSubject.getPdfs().getPdfs()) {

            pdfModels.add(
                    PDFModel.builder()
                            .id(pdf.getId())
                            .name(pdf.getName())
                            .build()
            );
        }

        return pdfModels;
    }

    // Download PDF
    @Override
@Transactional(readOnly = true)
public ResponseEntity<byte[]> downloadPDF(Long id) {

    PDF pdf = pdfRepo.findById(id)
            .orElseThrow(() ->
                    new RuntimeException("PDF not found: " + id));

    byte[] data = pdf.getData();

    return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(
                    HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"" + pdf.getName() + "\""
            )
            .contentLength(data.length)
            .body(data);
}
}
