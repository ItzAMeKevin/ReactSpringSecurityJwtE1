package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.exception.InvalidStateTransitionException;
import com.lacouf.rsbjwt.exception.UserNotFoundException;
import com.lacouf.rsbjwt.mapper.ContractMapper;
import com.lacouf.rsbjwt.model.*;
import com.lacouf.rsbjwt.repository.ContractRepository;
import com.lacouf.rsbjwt.service.dto.ContractDto;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ContractService {

    private final ContractRepository contractRepository;
    private final ContractMapper contractMapper;

    @Transactional(readOnly = true)
    public List<ContractDto> getContracts(Authentication authentication) {
        return contractMapper.toDtoList(
                contractRepository.findAllForUserEmail(authentication.getName()));
    }

    @Transactional(readOnly = true)
    public ContractDto getSignatoryContract(Authentication authentication, Long contractId) {
        return contractMapper.toDto(findSignatoryContract(authentication, contractId));
    }

    @Transactional(readOnly = true)
    public ContractDto getManagerContract(Authentication authentication, Long contractId) {
        return contractRepository
                .findByIdAndManager_Credentials_Email(contractId, authentication.getName())
                .map(contractMapper::toDto)
                .orElseThrow(UserNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public ContractDto getManagerContractForApplication(Authentication authentication, Long applicationId) {
        return contractRepository
                .findByJobApplication_IdAndManager_Credentials_Email(applicationId, authentication.getName())
                .map(contractMapper::toDto)
                .orElseThrow(UserNotFoundException::new);
    }

    @Transactional
    public ContractDto signManagerContract(Authentication authentication, Long contractId) {
        Contract contract = contractRepository
                .findByIdAndManager_Credentials_Email(contractId, authentication.getName())
                .orElseThrow(UserNotFoundException::new);

        if (contract.isSignedByManager()) {
            throw new InvalidStateTransitionException("errors.contractAlreadySigned");
        }
        Signature managerSignature = contract.getManager().getSignature();
        if (managerSignature == null || managerSignature.getImageData() == null
                || managerSignature.getImageData().length == 0) {
            throw new IllegalArgumentException("errors.signatureRequired");
        }

        try {
            contract.setContent(ContractPdfGenerator.addManagerSignature(
                    contract.getContent(), managerSignature.getImageData(), LocalDate.now()));
        } catch (java.io.IOException exception) {
            throw new UncheckedIOException("Could not add the manager signature to the contract PDF", exception);
        }
        contract.setSize(contract.getContent().length);
        contract.setSignature(managerSignature);
        contract.setSignedByManager(true);
        completeIfFullySigned(contract);
        return contractMapper.toDto(contractRepository.save(contract));
    }

    @Transactional
    public ContractDto signContract(Authentication authentication, Long contractId, byte[] signatureBytes) {
        Contract contract = findSignatoryContract(authentication, contractId);
        boolean isStudent = isStudentOf(contract, authentication.getName());

        if (isStudent ? contract.isSignedByStudent() : contract.isSignedByEmployer()) {
            throw new InvalidStateTransitionException("errors.contractAlreadySigned");
        }
        if (!contract.isSignedByManager()) {
            throw new InvalidStateTransitionException("errors.contractManagerSignatureRequired");
        }
        if (signatureBytes == null || signatureBytes.length == 0) {
            throw new IllegalArgumentException("errors.signatureRequired");
        }

        try {
            contract.setContent(isStudent
                    ? ContractPdfGenerator.addStudentSignature(contract.getContent(), signatureBytes, LocalDate.now())
                    : ContractPdfGenerator.addEmployerSignature(contract.getContent(), signatureBytes, LocalDate.now()));
        } catch (java.io.IOException exception) {
            throw new UncheckedIOException("Could not append the signature to the contract PDF", exception);
        }
        contract.setSize(contract.getContent().length);
        if (isStudent) {
            contract.setSignedByStudent(true);
        } else {
            contract.setSignedByEmployer(true);
        }
        completeIfFullySigned(contract);
        return contractMapper.toDto(contractRepository.save(contract));
    }

    private static void completeIfFullySigned(Contract contract) {
        if (contract.isSignedByManager() && contract.isSignedByStudent() && contract.isSignedByEmployer()) {
            contract.setStatus(Status.SIGNED);
            JobApplication application = contract.getJobApplication();
            application.completeSignatures();
            JobOffer offer = application.getJobOffer();
            if (offer.getStartingDate() != null && !offer.getStartingDate().isAfter(LocalDate.now())) {
                application.startInternship();
            }
        }
    }

    private Contract findSignatoryContract(Authentication authentication, Long contractId) {
        return contractRepository
                .findByIdForSignatory(contractId, authentication.getName())
                .orElseThrow(UserNotFoundException::new);
    }

    private static boolean isStudentOf(Contract contract, String email) {
        return email.equals(contract.getJobApplication().getStudent().getCredentials().getEmail());
    }
}
