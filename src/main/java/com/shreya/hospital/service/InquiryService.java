package com.shreya.hospital.service;

import com.shreya.hospital.dto.InquiryDto;
import com.shreya.hospital.dto.InquiryRequest;
import com.shreya.hospital.entity.Inquiry;
import com.shreya.hospital.exception.BadRequestException;
import com.shreya.hospital.exception.ResourceNotFoundException;
import com.shreya.hospital.repository.InquiryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class InquiryService {

    private static final DateTimeFormatter CODE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private final InquiryRepository inquiryRepository;

    public InquiryService(InquiryRepository inquiryRepository) {
        this.inquiryRepository = inquiryRepository;
    }

    @Transactional
    public InquiryDto submitPublicInquiry(InquiryRequest req) {
        if (!req.isConsent()) {
            throw new BadRequestException("Please accept the Privacy Policy consent checkbox before submitting.");
        }
        String phone = req.getPhone().replaceAll("[\\s-]+", "");
        if (!phone.matches("^[0-9]{10}$")) {
            throw new BadRequestException("Please enter a valid 10-digit mobile number.");
        }

        Inquiry inq = new Inquiry();
        inq.setInquiryCode(generateCode());
        inq.setName(req.getName().trim());
        inq.setPhone(phone);
        inq.setEmail(req.getEmail() != null ? req.getEmail().trim() : "");
        inq.setSubject((req.getSubject() != null && !req.getSubject().isBlank()) ? req.getSubject().trim() : "General Inquiry");
        inq.setMessage(req.getMessage().trim());
        inq.setRead(false);
        inq.setResolved(false);
        return toDto(inquiryRepository.save(inq));
    }

    @Transactional(readOnly = true)
    public Page<InquiryDto> searchAdmin(Boolean read, Boolean resolved, String q, Pageable pageable) {
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        return inquiryRepository.searchInquiries(read, resolved, cleanQ, pageable).map(this::toDto);
    }

    @Transactional
    public InquiryDto updateStatus(Long id, Boolean read, Boolean resolved, String internalNotes) {
        Inquiry inq = inquiryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry not found."));
        if (read != null) inq.setRead(read);
        if (resolved != null) inq.setResolved(resolved);
        if (internalNotes != null) inq.setInternalNotes(internalNotes.trim());
        return toDto(inquiryRepository.save(inq));
    }

    @Transactional
    public void delete(Long id) {
        Inquiry inq = inquiryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry not found."));
        inquiryRepository.delete(inq);
    }

    @Transactional(readOnly = true)
    public String exportCsv() {
        List<Inquiry> all = inquiryRepository.findAll();
        StringBuilder sb = new StringBuilder();
        sb.append("Code,Name,Phone,Email,Subject,Message,Read,Resolved,Internal Notes,Created At\n");
        for (Inquiry i : all) {
            sb.append(csv(i.getInquiryCode())).append(',')
              .append(csv(i.getName())).append(',')
              .append(csv(i.getPhone())).append(',')
              .append(csv(i.getEmail())).append(',')
              .append(csv(i.getSubject())).append(',')
              .append(csv(i.getMessage())).append(',')
              .append(i.isRead()).append(',')
              .append(i.isResolved()).append(',')
              .append(csv(i.getInternalNotes())).append(',')
              .append(csv(i.getCreatedAt() != null ? i.getCreatedAt().toString() : ""))
              .append('\n');
        }
        return sb.toString();
    }

    private String generateCode() {
        String datePart = LocalDate.now().format(CODE_DATE_FMT);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ENGLISH);
        return "INQ-" + datePart + "-" + suffix;
    }

    private String csv(String val) {
        if (val == null) return "\"\"";
        String clean = val.replace("\r", " ").replace("\n", " ");
        if (!clean.isEmpty() && (clean.charAt(0) == '=' || clean.charAt(0) == '+' || clean.charAt(0) == '-' || clean.charAt(0) == '@')) {
            clean = "'" + clean;
        }
        return "\"" + clean.replace("\"", "\"\"") + "\"";
    }

    private InquiryDto toDto(Inquiry i) {
        InquiryDto dto = new InquiryDto();
        dto.setId(i.getId());
        dto.setInquiryCode(i.getInquiryCode());
        dto.setName(i.getName());
        dto.setPhone(i.getPhone());
        dto.setEmail(i.getEmail());
        dto.setSubject(i.getSubject());
        dto.setMessage(i.getMessage());
        dto.setRead(i.isRead());
        dto.setResolved(i.isResolved());
        dto.setInternalNotes(i.getInternalNotes());
        dto.setCreatedAt(i.getCreatedAt());
        dto.setUpdatedAt(i.getUpdatedAt());
        return dto;
    }
}
