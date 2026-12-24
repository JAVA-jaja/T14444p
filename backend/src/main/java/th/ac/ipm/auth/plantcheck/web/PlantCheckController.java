package th.ac.ipm.auth.plantcheck.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import th.ac.ipm.auth.plantcheck.model.SavedCheck;
import th.ac.ipm.auth.plantcheck.service.CheckService;
import th.ac.ipm.auth.platform.CurrentUser;
import th.ac.ipm.auth.platform.PlantDirectory;
import th.ac.ipm.auth.platform.master.CountryReference;

/** Farmer API of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม (U2–U7, permission plant.check). */
@RestController
@RequestMapping("/api/plant-check")
public class PlantCheckController {
    private final CheckService service;
    private final PlantDirectory plants;

    public PlantCheckController(CheckService service, PlantDirectory plants) { this.service = service; this.plants = plants; }

    private static CurrentUser farmer(HttpServletRequest request) { return CurrentUser.from(request).require(CurrentUser.FARMER); }

    /** Table Country (destination countries, ISO 3166-1 without Thailand) in Thai alphabetical order: {code, name, nameEn}.
     *  Any signed-in user: the farmer check page and the Admin rule pages both pick countries from it. */
    @GetMapping("/countries")
    public List<Map<String, String>> countries(HttpServletRequest request) {
        CurrentUser.from(request);
        Map<String, Integer> order = new java.util.HashMap<>();
        Map<String, String> english = new java.util.HashMap<>();
        List<CountryReference.Entry> ref = CountryReference.entries();
        for (int i = 0; i < ref.size(); i++) { order.put(ref.get(i).code(), i); english.put(ref.get(i).code(), ref.get(i).nameEn()); }
        return plants.countries().stream()
                .sorted(java.util.Comparator.comparing((PlantDirectory.Country c) -> order.getOrDefault(c.code(), Integer.MAX_VALUE))
                        .thenComparing(PlantDirectory.Country::name))
                .map(c -> Map.of("code", c.code(), "name", c.name(), "nameEn", english.getOrDefault(c.code(), "")))
                .toList();
    }

    /** The plants a farmer can choose to check: only those that ระบบทะเบียนพันธุ์พืช has a variety of. */
    @GetMapping("/plants")
    public List<Map<String, String>> plants(HttpServletRequest request) {
        farmer(request);
        return plants.plants().entrySet().stream().filter(p -> plants.hasVarieties(p.getKey()))
                .map(p -> Map.of("plantId", p.getKey(), "name", p.getValue())).toList();
    }

    @GetMapping("/variety-dependence")
    public Map<String, Object> varietyDependence(@RequestParam String plantId, @RequestParam String activity, HttpServletRequest request) {
        farmer(request);
        return Map.of("needsVariety", service.needsVariety(plantId, activity),
                "varietyStatusMatters", service.varietyStatusMatters(plantId, activity));
    }

    @PostMapping("/evaluate")
    public Map<String, Object> evaluate(@RequestBody CheckService.CheckInput input, HttpServletRequest request) {
        farmer(request);
        return service.evaluate(input);
    }

    @PostMapping("/checks")
    public Map<String, Object> save(@RequestBody Map<String, Object> result, HttpServletRequest request) {
        return Map.of("id", service.save(farmer(request).id(), result).id);
    }

    @GetMapping("/checks/me")
    public List<SavedCheck> mine(HttpServletRequest request) { return service.mine(farmer(request).id()); }

    @GetMapping("/checks/{id}")
    public SavedCheck one(@PathVariable String id, HttpServletRequest request) { return service.mine(farmer(request).id(), id); }
}
