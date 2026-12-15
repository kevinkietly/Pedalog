package com.pedalog.api.bike;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.pedalog.api.error.BikeInUseException;
import com.pedalog.api.error.ResourceNotFoundException;

@WebMvcTest(BikeController.class)
class BikeControllerTest {

    private static final BikeResponse ROAD_BIKE =
            new BikeResponse(1L, "Synthetic Road Bike", BikeType.ROAD, "Demo data");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BikeService bikeService;

    @Test
    void listReturnsBikes() throws Exception {
        when(bikeService.findAll()).thenReturn(List.of(ROAD_BIKE));

        mockMvc.perform(get("/api/bikes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Synthetic Road Bike"))
                .andExpect(jsonPath("$[0].type").value("ROAD"));
    }

    @Test
    void getReturnsOneBike() throws Exception {
        when(bikeService.findById(1L)).thenReturn(ROAD_BIKE);

        mockMvc.perform(get("/api/bikes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Synthetic Road Bike"));
    }

    @Test
    void getUnknownBikeReturns404ProblemDetail() throws Exception {
        when(bikeService.findById(99L)).thenThrow(new ResourceNotFoundException("Bike", 99L));

        mockMvc.perform(get("/api/bikes/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Bike 99 was not found"));
    }

    @Test
    void getWithNonNumericIdReturns400() throws Exception {
        mockMvc.perform(get("/api/bikes/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(bikeService.create(any(BikeRequest.class))).thenReturn(ROAD_BIKE);

        mockMvc.perform(post("/api/bikes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Synthetic Road Bike", "type": "ROAD", "notes": "Demo data"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/bikes/1")))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createWithBlankNameAndNoTypeReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/bikes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.type").exists());

        verifyNoInteractions(bikeService);
    }

    @Test
    void createWithUnknownTypeReturns400() throws Exception {
        mockMvc.perform(post("/api/bikes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Synthetic Bike", "type": "UNICYCLE"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(bikeService);
    }

    @Test
    void updateReturnsTheUpdatedBike() throws Exception {
        when(bikeService.update(eq(1L), any(BikeRequest.class)))
                .thenReturn(new BikeResponse(1L, "Renamed", BikeType.ROAD, null));

        mockMvc.perform(put("/api/bikes/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Renamed", "type": "ROAD"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renamed"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/bikes/1")).andExpect(status().isNoContent());
    }

    @Test
    void deleteBikeWithRidesReturns409() throws Exception {
        doThrow(new BikeInUseException(1L)).when(bikeService).delete(1L);

        mockMvc.perform(delete("/api/bikes/1"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", containsString("still has rides")));
    }
}
