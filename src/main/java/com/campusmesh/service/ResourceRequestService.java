package com.campusmesh.service;

import com.campusmesh.repository.ResourceRepository;
import com.campusmesh.repository.ResourceRequestRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ResourceRequestService {

    private final ResourceRequestRepository resourceRequestRepository;
    private final ResourceRepository resourceRepository;
    private final UserService userService;

    public ResourceRequestService(
            ResourceRequestRepository resourceRequestRepository,
            ResourceRepository resourceRepository,
            UserService userService) {

        this.resourceRequestRepository = resourceRequestRepository;
        this.resourceRepository = resourceRepository;
        this.userService = userService;
    }

    // CREATE REQUEST
    public int createRequest(Long resourceId, String requesterUsername, String requesterFullName) {

        String ownerName =
                resourceRepository.findOwnerNameByResourceId(resourceId);

        // Resource doesn't exist
        if (ownerName == null) {
            return 0;
        }

        // Owner cannot request own resource
        if (ownerName.equalsIgnoreCase(requesterFullName)) {
            return -2;
        }

        // Prevent duplicate request
        boolean alreadyExists =
                resourceRequestRepository.existsByResourceAndRequester(
                        resourceId,
                        requesterUsername
                );

        if (alreadyExists) {
            return -1;
        }

        try {
            return resourceRequestRepository.createRequest(
                    resourceId,
                    requesterUsername
            );
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            // Database UNIQUE constraint prevented duplicate
            return -1;
        }
    }

    // GET ALL REQUESTS
    public List<Map<String, Object>> getAllRequests() {
        return resourceRequestRepository.findAll();
    }

    public List<Map<String, Object>> getRequestsForUser(String username) {
        if (username == null || username.isBlank()) {
            return List.of();
        }
        return resourceRequestRepository.findByRequester(username);
    }

    // GET REQUEST BY ID
    public Map<String, Object> getRequestById(Long id) {
        return resourceRequestRepository.findById(id);
    }

    // GET USER FULL NAME
    public String getUserFullName(String username) {

        Map<String, Object> user =
                userService.findUserByUsername(username);

        if (user == null) {
            return null;
        }

        return (String) user.get("full_name");
    }

    // UPDATE REQUEST STATUS
    public int updateStatus(Long id, String status) {

        if (status == null || !List.of("APPROVED", "REJECTED", "CANCELLED")
                .contains(status.trim().toUpperCase())) {
            return -2;
        }

        String currentStatus =
                resourceRequestRepository.findStatusById(id);

        if (currentStatus == null) {
            return 0;
        }

        if (!currentStatus.equals("PENDING")) {
            return -1;
        }

        return resourceRequestRepository.updateStatus(
                id,
                status.trim().toUpperCase(java.util.Locale.ROOT)
        );
    }

    // DELETE REQUEST
    public int deleteRequest(Long id) {
        return resourceRequestRepository.deleteRequest(id);
    }
}
