package com.campusmesh.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ResourceRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 150, message = "Title must not exceed 150 characters")
    private String title;

    @Size(max=4000) private String description;
    public java.time.LocalDateTime maintenanceFrom;
    public java.time.LocalDateTime maintenanceUntil;
    @jakarta.validation.constraints.AssertTrue(message="Supply an ordered maintenance period or leave both dates blank")
    public boolean isValidMaintenance(){
        return maintenanceFrom==null ? maintenanceUntil==null : maintenanceUntil!=null && maintenanceUntil.isAfter(maintenanceFrom);
    }
    @Size(max=150) public String location;
    @jakarta.validation.constraints.Positive public Integer capacity;
    public Boolean active;
    public Boolean maintenance;
    public java.time.LocalTime opens;
    public java.time.LocalTime closes;
    @jakarta.validation.constraints.AssertTrue(message="Closing time must be after opening")
    public boolean isValidHours(){return closes==null || closes.isAfter(opens==null?java.time.LocalTime.MIN:opens);}

    @NotBlank(message = "Owner name is required")
    @Size(max = 100, message = "Owner name must not exceed 100 characters")
    private String ownerName;

    @NotBlank(message = "Category is required")
    @Size(max = 50, message = "Category must not exceed 50 characters")
    private String category;

    public ResourceRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }
}