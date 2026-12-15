package com.inspoworks.ats.api.contoller;


import com.inspoworks.ats.api.model.AssetService;
import com.inspoworks.ats.api.service.AssetServiceService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import com.inspoworks.ats.api.base.model.Result;

@RestController
@RequestMapping("/rest/api/v1")
public class AssetServiceController {

    private static final Logger logger = LoggerFactory.getLogger(AssetServiceController.class);

    private final AssetServiceService assetServiceService;

    public AssetServiceController(AssetServiceService assetServiceService) {
        this.assetServiceService = assetServiceService;
    }

    // @PostMapping("/assetService")
    // public ResponseEntity<AssetService> create(@RequestBody AssetService assetService) {
    //     try {
    //         AssetService saved = assetServiceService.create(assetService);
    //         return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    //     } catch (Exception e) {
    //         logger.error("Error creating asset service", e);
    //         return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    //     }
    // }
@PostMapping("/assetService")
public Result<AssetService> create(@RequestBody AssetService assetService) {
    return assetServiceService.create(assetService);
}
    @GetMapping("/assetService")
    public ResponseEntity<List<AssetService>> findAll() {
        try {
            return ResponseEntity.ok(assetServiceService.findAll());
        } catch (Exception e) {
            logger.error("Error fetching asset services", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/assetService/{serviceId}")
    public ResponseEntity<AssetService> findById(@PathVariable String serviceId) {
        try {
            AssetService result = assetServiceService.findById(serviceId);
            if (result == null) return ResponseEntity.notFound().build();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error fetching asset service by id", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/assetService/asset/{assetId}")
    public ResponseEntity<List<AssetService>> findByAssetId(@PathVariable String assetId) {
        try {
            return ResponseEntity.ok(assetServiceService.findByAssetId(assetId));
        } catch (Exception e) {
            logger.error("Error fetching services for asset", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

   @PutMapping("/assetService")
public Result<AssetService> update(@RequestBody AssetService assetService) {
    return assetServiceService.update(assetService);
}

    @DeleteMapping("/assetService/{serviceId}")
    public ResponseEntity<Void> delete(@PathVariable String serviceId) {
        try {
            assetServiceService.delete(serviceId);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            logger.error("Error deleting asset service", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
