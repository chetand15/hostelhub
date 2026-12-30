package com.hostelhub;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ComplaintFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldCreateFilterAndResolveComplaintWithRoomLink() throws Exception {
        String studentJson = mockMvc.perform(post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rollNo\":\"CS25-999\",\"name\":\"Test Student\",\"email\":\"test.complaint@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        Number studentId = JsonPath.read(studentJson, "$.id");

        String roomJson = mockMvc.perform(post("/api/rooms")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"roomNumber\":\"T-101\",\"capacity\":2}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        Number roomId = JsonPath.read(roomJson, "$.id");

        String createdJson = mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"roomId\":" + roomId + ",\"category\":\"MAINTENANCE\",\"description\":\"Leaking tap\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.roomId").value(roomId))
            .andExpect(jsonPath("$.roomNumber").value("T-101"))
            .andExpect(jsonPath("$.status").value("OPEN"))
            .andReturn().getResponse().getContentAsString();
        Number complaintId = JsonPath.read(createdJson, "$.id");

        mockMvc.perform(get("/api/complaints").param("status", "OPEN"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.id == " + complaintId + ")].roomNumber").value("T-101"));

        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"RESOLVED\",\"resolutionNotes\":\"Replaced washer\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RESOLVED"))
            .andExpect(jsonPath("$.resolutionNotes").value("Replaced washer"));

        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"OPEN\",\"resolutionNotes\":\"Reopen attempt\"}"))
            .andExpect(status().isConflict());
    }

    @Test
    void shouldReturnBadRequestJsonOnInvalidCategory() throws Exception {
        mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":1,\"category\":\"INVALID_CAT\",\"description\":\"Bad enum test\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"))
            .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void shouldRejectUpdatingResolvedComplaintWithConflict() throws Exception {
        String studentBody = mockMvc.perform(post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rollNo\":\"CS25-998\",\"name\":\"Conflict Student\",\"email\":\"conflict.complaint@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long studentId = ((Number) com.jayway.jsonpath.JsonPath.read(studentBody, "$.id")).longValue();

        String complaintBody = mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"category\":\"MAINTENANCE\",\"description\":\"Broken fan\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long complaintId = ((Number) com.jayway.jsonpath.JsonPath.read(complaintBody, "$.id")).longValue();

        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"RESOLVED\",\"resolutionNotes\":\"Replaced capacitor\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RESOLVED"));

        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"OPEN\",\"resolutionNotes\":\"Reopen attempt\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void shouldReturnNotFoundOnNonexistentRoomId() throws Exception {
        String studentBody = mockMvc.perform(post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rollNo\":\"CS25-997\",\"name\":\"Room Check Student\",\"email\":\"room.notfound@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long studentId = ((Number) com.jayway.jsonpath.JsonPath.read(studentBody, "$.id")).longValue();

        mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"roomId\":999999,\"category\":\"MAINTENANCE\",\"description\":\"Missing room test\"}"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void shouldReturnNotFoundOnNonexistentStudentId() throws Exception {
        mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":999999,\"category\":\"MAINTENANCE\",\"description\":\"Missing student test\"}"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void shouldReturnBadRequestOnBlankDescription() throws Exception {
        String studentBody = mockMvc.perform(post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rollNo\":\"CS25-996\",\"name\":\"Blank Desc Student\",\"email\":\"blank.desc@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long studentId = ((Number) com.jayway.jsonpath.JsonPath.read(studentBody, "$.id")).longValue();

        mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"category\":\"MAINTENANCE\",\"description\":\"   \"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void shouldFilterComplaintsByStatus() throws Exception {
        String studentBody = mockMvc.perform(post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rollNo\":\"CS25-995\",\"name\":\"Filter Student\",\"email\":\"filter.status@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long studentId = ((Number) com.jayway.jsonpath.JsonPath.read(studentBody, "$.id")).longValue();

        String openBody = mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"category\":\"MAINTENANCE\",\"description\":\"Open complaint\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long openId = ((Number) com.jayway.jsonpath.JsonPath.read(openBody, "$.id")).longValue();

        String resolvedBody = mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"category\":\"CLEANLINESS\",\"description\":\"Resolved complaint\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long resolvedId = ((Number) com.jayway.jsonpath.JsonPath.read(resolvedBody, "$.id")).longValue();

        mockMvc.perform(patch("/api/complaints/" + resolvedId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"RESOLVED\",\"resolutionNotes\":\"Cleaned room\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RESOLVED"));

        mockMvc.perform(get("/api/complaints").param("status", "OPEN"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.id == " + openId + ")].status").value("OPEN"))
            .andExpect(jsonPath("$[?(@.id == " + resolvedId + ")]").isEmpty());

        mockMvc.perform(get("/api/complaints").param("status", "RESOLVED"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.id == " + resolvedId + ")].status").value("RESOLVED"))
            .andExpect(jsonPath("$[?(@.id == " + openId + ")]").isEmpty());
    }

    @Test
    void shouldPersistResolutionNotesOnGetById() throws Exception {
        String studentBody = mockMvc.perform(post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rollNo\":\"CS25-994\",\"name\":\"Notes Student\",\"email\":\"notes.persist@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long studentId = ((Number) com.jayway.jsonpath.JsonPath.read(studentBody, "$.id")).longValue();

        String complaintBody = mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"category\":\"MAINTENANCE\",\"description\":\"Leaking tap\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long complaintId = ((Number) com.jayway.jsonpath.JsonPath.read(complaintBody, "$.id")).longValue();

        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"RESOLVED\",\"resolutionNotes\":\"Replaced washer and tested pressure\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.resolutionNotes").value("Replaced washer and tested pressure"));

        mockMvc.perform(get("/api/complaints/" + complaintId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(complaintId))
            .andExpect(jsonPath("$.status").value("RESOLVED"))
            .andExpect(jsonPath("$.resolutionNotes").value("Replaced washer and tested pressure"));
    }

    @Test
    void shouldReturnLinkedRoomDetailsOnGetById() throws Exception {
        String studentBody = mockMvc.perform(post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rollNo\":\"CS25-993\",\"name\":\"Room Detail Student\",\"email\":\"room.detail@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long studentId = ((Number) com.jayway.jsonpath.JsonPath.read(studentBody, "$.id")).longValue();

        String roomBody = mockMvc.perform(post("/api/rooms")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"roomNumber\":\"B-402\",\"capacity\":2}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long roomId = ((Number) com.jayway.jsonpath.JsonPath.read(roomBody, "$.id")).longValue();

        String complaintBody = mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"roomId\":" + roomId + ",\"category\":\"MAINTENANCE\",\"description\":\"Flickering tube light\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long complaintId = ((Number) com.jayway.jsonpath.JsonPath.read(complaintBody, "$.id")).longValue();

        mockMvc.perform(get("/api/complaints/" + complaintId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(complaintId))
            .andExpect(jsonPath("$.roomId").value(roomId))
            .andExpect(jsonPath("$.roomNumber").value("B-402"));
    }

    @Test
    void shouldAdvanceUpdatedAtAfterStatusPatch() throws Exception {
        String studentBody = mockMvc.perform(post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rollNo\":\"CS25-992\",\"name\":\"Timestamp Student\",\"email\":\"updated.at@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long studentId = ((Number) com.jayway.jsonpath.JsonPath.read(studentBody, "$.id")).longValue();

        String complaintBody = mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"category\":\"MAINTENANCE\",\"description\":\"AC not cooling\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long complaintId = ((Number) com.jayway.jsonpath.JsonPath.read(complaintBody, "$.id")).longValue();
        java.time.Instant initialUpdatedAt = java.time.Instant.parse(com.jayway.jsonpath.JsonPath.read(complaintBody, "$.updatedAt").toString());

        Thread.sleep(10);

        String patchedBody = mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"IN_PROGRESS\",\"resolutionNotes\":\"Technician assigned\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        java.time.Instant patchedUpdatedAt = java.time.Instant.parse(com.jayway.jsonpath.JsonPath.read(patchedBody, "$.updatedAt").toString());

        org.junit.jupiter.api.Assertions.assertTrue(patchedUpdatedAt.isAfter(initialUpdatedAt));
    }

    @Test
    void shouldReturnNotFoundOnPatchingNonexistentComplaint() throws Exception {
        mockMvc.perform(patch("/api/complaints/999999/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"IN_PROGRESS\",\"resolutionNotes\":\"Missing complaint test\"}"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void shouldReturnBadRequestOnMalformedJsonInStatusPatch() throws Exception {
        String studentBody = mockMvc.perform(post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rollNo\":\"CS25-991\",\"name\":\"Malformed Json Student\",\"email\":\"malformed.patch@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long studentId = ((Number) com.jayway.jsonpath.JsonPath.read(studentBody, "$.id")).longValue();

        String complaintBody = mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"category\":\"MAINTENANCE\",\"description\":\"Broken latch\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long complaintId = ((Number) com.jayway.jsonpath.JsonPath.read(complaintBody, "$.id")).longValue();

        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{bad-json"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void shouldReturnConflictWhenPatchingResolvedComplaint() throws Exception {
        String studentBody = mockMvc.perform(post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rollNo\":\"CS25-990\",\"name\":\"Conflict Student\",\"email\":\"conflict.resolved@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long studentId = ((Number) com.jayway.jsonpath.JsonPath.read(studentBody, "$.id")).longValue();

        String complaintBody = mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"category\":\"MAINTENANCE\",\"description\":\"Faulty switchboard\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long complaintId = ((Number) com.jayway.jsonpath.JsonPath.read(complaintBody, "$.id")).longValue();

        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"RESOLVED\",\"resolutionNotes\":\"Replaced MCB\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RESOLVED"));

        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"IN_PROGRESS\",\"resolutionNotes\":\"Reopening attempt\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    void shouldReturnBadRequestOnInvalidCategoryEnum() throws Exception {
        String studentBody = mockMvc.perform(post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rollNo\":\"CS25-989\",\"name\":\"Invalid Enum Student\",\"email\":\"invalid.enum@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long studentId = ((Number) com.jayway.jsonpath.JsonPath.read(studentBody, "$.id")).longValue();

        mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"category\":\"NOT_A_VALID_CATEGORY\",\"description\":\"Broken fan\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void shouldReturnNotFoundOnMissingRoomId() throws Exception {
        String studentBody = mockMvc.perform(post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rollNo\":\"CS25-988\",\"name\":\"Missing Room Student\",\"email\":\"missing.room@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long studentId = ((Number) com.jayway.jsonpath.JsonPath.read(studentBody, "$.id")).longValue();

        mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"roomId\":999999,\"category\":\"MAINTENANCE\",\"description\":\"Broken window lock\"}"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void shouldReturnNotFoundOnMissingStudentId() throws Exception {
        mockMvc.perform(post("/api/complaints")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":999999,\"category\":\"MAINTENANCE\",\"description\":\"Broken chair\"}"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void shouldReturnNotFoundOnFetchingNonexistentComplaint() throws Exception {
        mockMvc.perform(get("/api/complaints/999999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void shouldReturnBadRequestOnNonNumericComplaintId() throws Exception {
        mockMvc.perform(get("/api/complaints/abc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void shouldReturnBadRequestOnPatchingNonNumericComplaintId() throws Exception {
        mockMvc.perform(patch("/api/complaints/abc/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"IN_PROGRESS\"}")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400)).andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void shouldReturnBadRequestOnInvalidComplaintStatus() throws Exception {
        mockMvc.perform(patch("/api/complaints/1/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INVALID_STATUS\"}")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400)).andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void shouldReturnBadRequestOnPatchingMalformedJson() throws Exception {
        mockMvc.perform(patch("/api/complaints/1/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"IN_PROGRESS\"")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400)).andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void shouldReturnBadRequestOnPatchingEmptyBody() throws Exception {
        mockMvc.perform(patch("/api/complaints/1/status").contentType(MediaType.APPLICATION_JSON).content("")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400)).andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void shouldReturnUnsupportedMediaTypeOnPatchingWithoutContentType() throws Exception {
        mockMvc.perform(patch("/api/complaints/1/status").content("{\"status\":\"IN_PROGRESS\"}")).andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void shouldReturnNotAcceptableOnUnsupportedAcceptHeader() throws Exception {
        mockMvc.perform(get("/api/complaints/1").accept(MediaType.APPLICATION_XML)).andExpect(status().isNotAcceptable());
    }

    @Test
    void shouldReturnMethodNotAllowedOnDeletingComplaint() throws Exception {
        mockMvc.perform(delete("/api/complaints/1")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void shouldReturnNotFoundOnUnknownComplaintsSubPath() throws Exception {
        mockMvc.perform(get("/api/complaints/1/unknown-subpath")).andExpect(status().isNotFound());
    }

    @Test
    void shouldHandleTrailingSlashOnComplaintsList() throws Exception {
        mockMvc.perform(get("/api/complaints/")).andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnBadRequestOnUrlEncodedNonNumericComplaintId() throws Exception {
        mockMvc.perform(get("/api/complaints/%20abc%20")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400)).andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void shouldReturnNotFoundForZeroOrNegativeComplaintId() throws Exception {
        mockMvc.perform(get("/api/complaints/0")).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404)).andExpect(jsonPath("$.error").value("Not Found"));
        mockMvc.perform(get("/api/complaints/-1")).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404)).andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void shouldReturnNotFoundForZeroOrNegativeComplaintIdOnPatch() throws Exception {
        mockMvc.perform(patch("/api/complaints/0/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"IN_PROGRESS\"}")).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404)).andExpect(jsonPath("$.error").value("Not Found"));
        mockMvc.perform(patch("/api/complaints/-1/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"IN_PROGRESS\"}")).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404)).andExpect(jsonPath("$.error").value("Not Found"));
    }
}
