package edu.sst.peertutoringexchange.controller;

import static org.hamcrest.Matchers.anEmptyMap;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.peertutoringexchange.exception.DuplicateTutorProfileEmailException;
import edu.sst.peertutoringexchange.exception.TutorProfileNotFoundException;
import edu.sst.peertutoringexchange.service.TutorProfileService;
import edu.sst.peertutoringexchange.service.TutoringOfferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Loads only the controllers and the exception handler. The services are fakes, so no database is needed.
@WebMvcTest
class ApiErrorHandlingTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TutorProfileService profileService;

    @MockitoBean
    private TutoringOfferService offerService;

    @Test
    void invalidCreateIsRejectedBeforeTheServiceRuns() throws Exception {
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": " A ", "email": "bad", "bio": "abc", "tags": ["java", " "]}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.bio").exists())
                .andExpect(jsonPath("$.errors['tags[1]']").exists());
        verifyNoInteractions(profileService);
    }

    @Test
    void replaceNeedsEveryField() throws Exception {
        mvc.perform(put("/api/listings/1").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "Java practice"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.tags").exists())
                .andExpect(jsonPath("$.errors.ownerId").exists());
        verifyNoInteractions(offerService);
    }

    @Test
    void patchRejectsExplicitNullButOnlyForThatField() throws Exception {
        mvc.perform(patch("/api/profiles/1").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": null}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").doesNotExist());
        verifyNoInteractions(profileService);
    }

    @Test
    void patchAcceptsAnEmptyObjectAndEmptyTags() throws Exception {
        mvc.perform(patch("/api/profiles/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/listings/1").contentType(MediaType.APPLICATION_JSON).content("""
                        {"tags": []}"""))
                .andExpect(status().isOk());
    }

    @Test
    void invalidIdsAndPagingAreRejected() throws Exception {
        mvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.id").exists());
        mvc.perform(get("/api/profiles/abc"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.id").exists());
        for (String route : new String[] {"/api/profiles?", "/api/profiles/search?tag=java&", "/api/listings?",
                "/api/listings/search?tag=java&", "/api/listings/by-owner/1?"}) {
            mvc.perform(get(route + "page=-1&size=101"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.page").exists())
                    .andExpect(jsonPath("$.errors.size").exists());
        }
        verifyNoInteractions(profileService, offerService);
    }

    @Test
    void searchTagIsRequiredAndTrimmed() throws Exception {
        mvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.tag").exists());
        mvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.tag").exists());

        mvc.perform(get("/api/profiles/search").param("tag", " java ")).andExpect(status().isOk());
        // Also proves the default page and size.
        verify(profileService).searchByTag("java", 0, 10);
    }

    @Test
    void serviceExceptionsBecomeTheRightStatus() throws Exception {
        when(profileService.findById(99L)).thenThrow(new TutorProfileNotFoundException(99L));
        when(profileService.create(any())).thenThrow(new DuplicateTutorProfileEmailException("asha@example.test"));

        mvc.perform(get("/api/profiles/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Tutor profile 99 was not found"))
                .andExpect(jsonPath("$.errors").value(anEmptyMap()));
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Asha", "email": "asha@example.test", "bio": "Teaches Java", "tags": []}"""))
                .andExpect(status().isConflict());
    }

    @Test
    void unexpectedErrorReturnsSafe500() throws Exception {
        when(profileService.findAll(anyInt(), anyInt())).thenThrow(new RuntimeException("secret database detail"));

        mvc.perform(get("/api/profiles"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors").value(anEmptyMap()));
    }

    @Test
    void malformedRequestsAndFrameworkErrorsKeepTheirStatus() throws Exception {
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("{bad json"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/profiles").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(delete("/api/profiles/1"))
                .andExpect(status().isMethodNotAllowed());
    }
}
