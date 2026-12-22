package edu.sst.homerepairservicehub;

import com.jayway.jsonpath.JsonPath;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HomeRepairServiceHubIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RepairRequestRepository repairRequestRepository;

    @Autowired
    private CustomerProfileRepository customerProfileRepository;

    @BeforeEach
    void resetDatabase() {
        repairRequestRepository.deleteAll();
        customerProfileRepository.deleteAll();
    }

    private long createSamPatel() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sam Patel",
                                  "email": "sam@example.test",
                                  "description": "Customer in North District",
                                  "tags": ["north-district"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.description").value("Customer in North District"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("north-district")))
                .andReturn();

        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private long createLeakingTap(long ownerId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Leaking kitchen tap",
                                  "description": "Kitchen tap leaks at the base",
                                  "tags": ["plumbing"],
                                  "customerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$.description").value("Kitchen tap leaks at the base"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("plumbing")))
                .andExpect(jsonPath("$.customerId").value(ownerId))
                .andExpect(jsonPath("$.owner").doesNotExist())
                .andReturn();

        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    @Test
    void walkthroughCreateSearchAndOwnerLookup() throws Exception {
        long samId = createSamPatel();
        long tapId = createLeakingTap(samId);

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(samId));

        mockMvc.perform(get("/api/profiles/{id}", samId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("sam@example.test"));

        mockMvc.perform(get("/api/profiles/search").param("tag", "NoRtH-DiStRiCt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(samId));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(tapId));

        mockMvc.perform(get("/api/listings/{id}", tapId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(samId))
                .andExpect(jsonPath("$.owner").doesNotExist());

        mockMvc.perform(get("/api/listings/search").param("tag", "PLUMBING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Leaking kitchen tap"));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", samId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(tapId));
    }

    @Test
    void profilePutAndPatchPreserveIdAndHandleExplicitNull() throws Exception {
        long samId = createSamPatel();

        mockMvc.perform(put("/api/profiles/{id}", samId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Samir Patel",
                                  "email": "SAM@example.test",
                                  "description": "Updated North District",
                                  "tags": ["north-district", "weekend"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(samId))
                .andExpect(jsonPath("$.name").value("Samir Patel"))
                .andExpect(jsonPath("$.email").value("SAM@example.test"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("north-district", "weekend")));

        mockMvc.perform(patch("/api/profiles/{id}", samId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sam Patel",
                                  "email": null,
                                  "description": null,
                                  "tags": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(samId))
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.email").value("SAM@example.test"))
                .andExpect(jsonPath("$.description").value("Updated North District"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("north-district", "weekend")));

        mockMvc.perform(patch("/api/profiles/{id}", samId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tags": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags", hasSize(0)));
    }

    @Test
    void listingPutAndPatchPreserveUnchangedFields() throws Exception {
        long samId = createSamPatel();
        long tapId = createLeakingTap(samId);

        mockMvc.perform(put("/api/listings/{id}", tapId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Replaced sink trap",
                                  "description": "Water drips under sink trap",
                                  "tags": ["plumbing", "urgent", "PLUMBING"],
                                  "customerId": %d
                                }
                                """.formatted(samId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(tapId))
                .andExpect(jsonPath("$.title").value("Replaced sink trap"))
                .andExpect(jsonPath("$.tags", hasSize(2)));

        mockMvc.perform(patch("/api/listings/{id}", tapId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": null,
                                  "title": "Kitchen sink leak"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Kitchen sink leak"))
                .andExpect(jsonPath("$.description").value("Water drips under sink trap"))
                .andExpect(jsonPath("$.tags", hasSize(2)))
                .andExpect(jsonPath("$.customerId").value(samId));
    }

    @Test
    void duplicateEmailReturnsConflictCaseInsensitively() throws Exception {
        createSamPatel();

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Other Sam",
                                  "email": "SAM@EXAMPLE.TEST",
                                  "description": "East District",
                                  "tags": ["east-district"]
                                }
                                """))
                .andExpect(status().isConflict());

        MvcResult second = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Maya Rao",
                                  "email": "maya@example.test",
                                  "description": "West District",
                                  "tags": ["west-district"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long mayaId = ((Number) JsonPath.read(second.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(patch("/api/profiles/{id}", mayaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "Sam@Example.Test"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void emptyResultsAndNotFoundCases() throws Exception {
        long samId = createSamPatel();

        mockMvc.perform(get("/api/profiles/search").param("tag", "no-such-tag"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/search").param("tag", "electrical"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", samId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/profiles/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/by-owner/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Orphan job",
                                  "description": "Missing owner check",
                                  "tags": ["carpentry"],
                                  "customerId": 99999
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidInputsReturnBadRequest() throws Exception {
        long samId = createSamPatel();

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   ",
                                  "email": "not-an-email",
                                  "description": "Invalid",
                                  "tags": ["  "]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", samId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   "
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "description": "Bad listing",
                                  "tags": ["plumbing"],
                                  "customerId": 0
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/search").param("tag", ""))
                .andExpect(status().isBadRequest());
    }
}
