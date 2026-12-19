package th.ac.ipm.auth.platform;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Read-only facade for the shared plant and variety reference tables. */
@RestController
@RequestMapping("/api/plant-registry")
public class PlantRegistryController {
    private final PlantDirectory directory;
    public PlantRegistryController(PlantDirectory directory) { this.directory = directory; }
    @GetMapping("/plants") public List<Map<String,String>> plants(HttpServletRequest r) { CurrentUser.from(r); return directory.plants().entrySet().stream().map(p -> Map.of("plantId",p.getKey(),"name",p.getValue())).toList(); }
    @GetMapping("/plants/{id}") public Map<String,Object> plant(@PathVariable String id,HttpServletRequest r) { CurrentUser.from(r); return directory.plantExists(id) ? Map.of("found",true,"plantId",id,"name",directory.plantName(id)) : Map.of("found",false,"plantId",id); }
    @GetMapping("/plants/{id}/varieties") public List<Map<String,Object>> varieties(@PathVariable String id,HttpServletRequest r) { CurrentUser.from(r); if (!directory.plantExists(id)) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND,"ไม่พบพืชในทะเบียน"); return directory.varieties(id).stream().map(v -> Map.<String,Object>of("varietyId",v.varietyId(),"name",v.name())).toList(); }
    @GetMapping("/varieties/{id}/status") public Map<String,Object> variety(@PathVariable String id,HttpServletRequest r) { CurrentUser.from(r); return directory.variety(id).map(v -> { Map<String,Object> m = new java.util.LinkedHashMap<>(); m.put("found",true); m.put("varietyId",id); m.put("name",v.name()); m.put("registryStatus",v.registryStatus()); m.put("registered",v.registered()); m.put("protected",v.isProtected()); return m; }).orElse(Map.of("found",false,"varietyId",id)); }
}
