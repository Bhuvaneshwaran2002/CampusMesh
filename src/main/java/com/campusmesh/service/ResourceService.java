package com.campusmesh.service;

import com.campusmesh.dto.ResourceRequest;
import com.campusmesh.repository.ResourceRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import org.springframework.cache.annotation.CacheEvict;

import java.util.List;
import java.util.Map;

@Service
public class ResourceService {

    private final ResourceRepository resourceRepository;

    private final AuditLogService audit;
    private final com.campusmesh.messaging.KafkaProducerService events;
    public ResourceService(ResourceRepository resourceRepository, AuditLogService audit, com.campusmesh.messaging.KafkaProducerService events) {
        this.audit=audit;
        this.events=events;
        this.resourceRepository = resourceRepository;
    }

    @CacheEvict(value="resources",allEntries=true)
    @org.springframework.transaction.annotation.Transactional
    public long save(Long id,ResourceRequest request){
        long saved=resourceRepository.save(id,request);
        if(saved>0) record(saved,id==null?"RESOURCE_CREATED":"RESOURCE_UPDATED");
        return saved;
    }

    private void record(long id,String action){
        var actor=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        audit.record(actor.getName(),action,"RESOURCE",id,"Directory change");
        events.resourceChanged(id,action);
    }
    // GET ALL
    @Cacheable("resources")
    public List<Map<String, Object>> getAllResources() {
        return resourceRepository.findAll();
    }

    // GET BY ID
    public Map<String, Object> getResourceById(Long id) {
        return resourceRepository.findById(id);
    }

    @CacheEvict(value="resources",allEntries=true)
    @org.springframework.transaction.annotation.Transactional
    public int deleteResource(Long id) {
        int changed=resourceRepository.deleteResource(id);
        if(changed==1) record(id,"RESOURCE_DEACTIVATED");
        return changed;
    }
}