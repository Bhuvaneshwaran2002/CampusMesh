package com.campusmesh.controller;

import com.campusmesh.dto.ResourceRequest;
import com.campusmesh.service.ResourceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {

    private final ResourceService resourceService;

    public ResourceController(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    // GET all resources
    @GetMapping
    public ResponseEntity<List<Map<String,Object>>> getAllResources(
            @RequestParam(defaultValue="") String search,
            @RequestParam(defaultValue="") String category,
            @RequestParam(required=false) Integer page,
            @RequestParam(defaultValue="20") int size) {
        if(size<1 || size>100 || (page!=null && page<0)) throw new IllegalArgumentException();
        var term=search.toLowerCase(java.util.Locale.ROOT);
        var rows=resourceService.getAllResources().stream()
            .filter(r->category.isBlank() || category.equalsIgnoreCase((String)r.get("category")))
            .filter(r->term.isBlank() || java.util.stream.Stream.of("title","description","owner_name","location")
                .anyMatch(k->java.util.Objects.toString(r.get(k),"").toLowerCase(java.util.Locale.ROOT).contains(term)))
            .toList();
        return ResponseEntity.ok().header("X-Total-Count",String.valueOf(rows.size()))
            .body(page==null?rows:rows.stream().skip((long)page*size).limit(size).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getResourceById(
            @PathVariable Long id
    ) {

        Map<String, Object> resource =
                resourceService.getResourceById(id);

        if (resource == null) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "status", 404,
                            "message", "Resource not found",
                            "success", false
                    ));
        }

        return ResponseEntity.ok(resource);
    }

    // POST create resource
    @PostMapping
    public ResponseEntity<?> createResource(
            @Valid @RequestBody ResourceRequest request
    ) {

        long rowsInserted = resourceService.save(null,request);
        if (rowsInserted > 0) {

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(Map.of(
                            "status", 201,
                            "message", "Resource created successfully!",
                            "success", true
                    ));
        }

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "status", 500,
                        "message", "Failed to create resource",
                        "success", false
                ));
    }

    // PUT update resource
    @PutMapping("/{id}")
    public ResponseEntity<?> updateResource(
            @PathVariable Long id,
            @Valid @RequestBody ResourceRequest request
    ) {

        int rowsUpdated=resourceService.save(id,request)>0?1:0;

        if (rowsUpdated == 1) {

            return ResponseEntity.ok(
                    Map.of(
                            "status", 200,
                            "message", "Resource updated successfully!",
                            "success", true
                    )
            );
        }

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of(
                        "status", 404,
                        "message", "Resource not found",
                        "success", false
                ));
    }

    // DELETE resource
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteResource(
            @PathVariable Long id
    ) {

        int rowsDeleted =
                resourceService.deleteResource(id);

        if (rowsDeleted == 1) {

            return ResponseEntity
                    .noContent()
                    .build();
        }

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of(
                        "status", 404,
                        "message", "Resource not found",
                        "success", false
                ));
    }
}