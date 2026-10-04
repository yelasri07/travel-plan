package com.travelplan.travelservice.models;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Entity 
@Getter 
@Setter 
@Builder 
public class Destination extends Auditable {
    
    @Id 
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    private String location;
    private String description;
    private String accommodation;
    @ManyToOne
    @JoinColumn(name = "travel_id")
    private Travel travel;

}
