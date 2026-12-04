package com.shreya.hospital;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ShreyaHospitalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publicEndpointsAndSeededDataWork() throws Exception {
        mockMvc.perform(get("/api/hospital"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Shreya Hospital"));

        mockMvc.perform(get("/api/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(16))));

        mockMvc.perform(get("/api/specialties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(10))));

        mockMvc.perform(get("/api/facilities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(11))));

        mockMvc.perform(get("/api/panels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tpa", hasSize(greaterThanOrEqualTo(19))));

        mockMvc.perform(get("/api/homepage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.featuredDoctors", not(empty())))
                .andExpect(jsonPath("$.featuredSpecialties", not(empty())));

        mockMvc.perform(get("/api/pages/about"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("about"));

        mockMvc.perform(get("/api/seo/home"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSlug").value("home"));
    }

    @Test
    void appointmentBookingAndValidationWork() throws Exception {
        // Next Monday (guaranteed OPD day)
        LocalDate nextMonday = LocalDate.now().plusDays(1);
        while (nextMonday.getDayOfWeek() != DayOfWeek.MONDAY) {
            nextMonday = nextMonday.plusDays(1);
        }

        String validBody = """
            {
              "patientName": "Test Patient",
              "phone": "9876543210",
              "email": "patient@example.com",
              "genderAge": "30 / Male",
              "specialty": "orthopaedics",
              "doctorId": "dr-kc-mishra",
              "date": "%s",
              "timeSlot": "Morning (09:00 AM - 01:00 PM)",
              "notes": "Knee pain checkup",
              "consent": true
            }
            """.formatted(nextMonday.toString());

        mockMvc.perform(post("/api/appointments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.token", startsWith("SHR-")));

        // Missing CSRF should be rejected (403)
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isForbidden());

        // Past date should be rejected (400)
        String pastBody = validBody.replace(nextMonday.toString(), "2020-01-01");
        mockMvc.perform(post("/api/appointments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pastBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void securityControlsBlockUnauthorizedAndOldHardcodedPasswords() throws Exception {
        // Unauthenticated admin access -> 401
        mockMvc.perform(get("/admin/api/stats")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/api/appointments")).andExpect(status().isUnauthorized());

        // Old hardcoded passwords MUST NOT work
        mockMvc.perform(post("/admin/api/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"shreya@2026\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/admin/api/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"ShreyaAdmin@2026\"}"))
                .andExpect(status().isUnauthorized());

        // Valid login with configured test admin password
        MvcResult loginRes = mockMvc.perform(post("/admin/api/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"TestAdminPassword@2026!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.user.role").value("SUPER_ADMIN"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginRes.getRequest().getSession(false);
        assertNotNull(session);

        // Authenticated stats & migrated appointment check
        mockMvc.perform(get("/admin/api/stats").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDoctors", greaterThanOrEqualTo(16)));
    }

    @Test
    @WithMockUser(username = "content_mgr", roles = {"CONTENT_MANAGER"})
    void rbacEnforcesRolePermissions() throws Exception {
        // Content manager can access doctors
        mockMvc.perform(get("/admin/api/doctors")).andExpect(status().isOk());
        // Content manager CANNOT access settings, appointments, or user management
        mockMvc.perform(get("/admin/api/settings")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/api/appointments")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/api/users")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"SUPER_ADMIN"})
    void adminCmsDoctorSpecialtyAndMediaUploadCrudWork() throws Exception {
        // 1. Create Specialty
        String specJson = """
            {
              "name": "Neurology & Stroke",
              "icon": "fa-brain",
              "badge": "24x7 Stroke Unit",
              "shortDescription": "Comprehensive brain and spine care",
              "procedures": ["EEG", "Stroke Thrombolysis"],
              "opdAvailable": true,
              "featured": true,
              "active": true,
              "displayOrder": 99
            }
            """;
        MvcResult specRes = mockMvc.perform(post("/admin/api/specialties")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(specJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("neurology-stroke"))
                .andReturn();
        Long specId = objectMapper.readTree(specRes.getResponse().getContentAsString()).get("id").asLong();

        // 2. Create Doctor linked to new specialty
        String docJson = """
            {
              "fullName": "Dr. Neha Verma",
              "qualification": "MBBS, DM (Neurology)",
              "designation": "Senior Neurologist",
              "experience": "11+ Years",
              "specialtyId": %d,
              "consultationDays": "Monday to Saturday",
              "consultationHours": "10:00 AM - 01:00 PM",
              "availableDays": ["MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY","SATURDAY"],
              "availableSlots": ["morning"],
              "active": true,
              "featured": true,
              "displayOrder": 50
            }
            """.formatted(specId);
        MvcResult docRes = mockMvc.perform(post("/admin/api/doctors")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(docJson))
                .andExpect(status().isCreated())
                .andReturn();
        Long docId = objectMapper.readTree(docRes.getResponse().getContentAsString()).get("id").asLong();

        // Verify reflected on public API
        mockMvc.perform(get("/api/doctors?specialty=neurology-stroke"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fullName").value("Dr. Neha Verma"));

        // 3. Test File Upload Validation: reject fake PNG (text payload)
        MockMultipartFile fakePng = new MockMultipartFile(
                "file", "evil.png", "image/png", "<?php echo 'hack'; ?>".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/admin/api/media/upload")
                        .file(fakePng)
                        .param("folder", "doctors")
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        // 4. Test valid PNG magic bytes upload
        byte[] validPngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00};
        MockMultipartFile realPng = new MockMultipartFile("file", "photo.png", "image/png", validPngBytes);
        MvcResult uploadRes = mockMvc.perform(multipart("/admin/api/media/upload")
                        .file(realPng)
                        .param("folder", "doctors")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url", startsWith("/uploads/doctors/")))
                .andReturn();
        JsonNode upJson = objectMapper.readTree(uploadRes.getResponse().getContentAsString());
        assertTrue(upJson.get("url").asText().endsWith(".png"));

        // 5. Clean up created doctor & specialty
        mockMvc.perform(delete("/admin/api/doctors/" + docId).with(csrf())).andExpect(status().isOk());
        mockMvc.perform(delete("/admin/api/specialties/" + specId).with(csrf())).andExpect(status().isOk());
    }
}
