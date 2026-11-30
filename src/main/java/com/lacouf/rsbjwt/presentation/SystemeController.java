package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.service.ContractService;
import com.lacouf.rsbjwt.service.SystemeService;
import com.lacouf.rsbjwt.service.dto.ContractDto;
import com.lacouf.rsbjwt.service.dto.NotificationDto;

import java.io.IOException;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import lombok.RequiredArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class SystemeController {
    private final SystemeService systemeService;
    private final ContractService contractService;

    @GetMapping
    public ResponseEntity<List<NotificationDto>> getNotifications(Authentication authentication) {
        return ResponseEntity.ok(systemeService.getNotifications(authentication));
    }

    @PutMapping("/{notificationId}/read")
    public ResponseEntity<NotificationDto> markAsRead(@PathVariable Long notificationId, Authentication authentication) {
        return ResponseEntity.ok(systemeService.updateNotificationStatus(authentication, notificationId));
    }

    @PostMapping("/signature")
    public ResponseEntity<Void> uploadSignature(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) throws IOException {
        systemeService.saveSignature(authentication, file.getBytes());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/signature")
    public ResponseEntity<byte[]> getSignature(Authentication authentication) {
        byte[] image = systemeService.getSignatureImage(authentication);
        if (image == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(image);
    }

    @GetMapping("/contract")
    public ResponseEntity<List<ContractDto>> getContract(Authentication authentication) {
        return ResponseEntity.ok(contractService.getContracts(authentication));
    }

    @GetMapping("/contract/{contractId}")
    @PreAuthorize("hasAnyAuthority('STUDENT', 'EMPLOYER')")
    public ResponseEntity<ContractDto> getSignatoryContract(
            @PathVariable Long contractId,
            Authentication authentication) {
        return ResponseEntity.ok(contractService.getSignatoryContract(authentication, contractId));
    }

    @PostMapping("/contract/{contractId}/sign")
    @PreAuthorize("hasAnyAuthority('STUDENT', 'EMPLOYER')")
    public ResponseEntity<ContractDto> signContract(
            @PathVariable Long contractId,
            @RequestParam("file") MultipartFile file,
            Authentication authentication) throws IOException {
        return ResponseEntity.ok(contractService.signContract(authentication, contractId, file.getBytes()));
    }

}
