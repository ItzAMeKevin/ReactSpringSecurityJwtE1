package com.lacouf.rsbjwt.model;

import com.lacouf.rsbjwt.model.auth.Credentials;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("MANAGER")
@Getter
@Setter
@NoArgsConstructor
public class Manager extends User {

    @Column (unique = true, nullable = false)
    private String matricule;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Programe programe;

    @OneToOne(optional = true)
    @JoinColumn(name = "contract_id", unique = true)
    private Contract contract;
    
    @Builder
    public Manager(
            Long id, String firstName, String lastName, String email, String password,
            String matricule, Programe programe){
        super(id, firstName, lastName, Credentials.builder().email(email).password(password).role(Role.MANAGER).build(), null);
        this.matricule = matricule;
        this.programe = programe;
    }
}
