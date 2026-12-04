package th.ac.ipm.auth.plant.dto;

import th.ac.ipm.auth.plant.model.PlantVariety;

import java.util.List;

public record PlantVarietyPageResponse(
        List<PlantVariety> items,
        int page,
        int size,
        long total
) {
}
