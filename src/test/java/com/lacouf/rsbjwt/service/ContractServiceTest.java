package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.exception.InvalidStateTransitionException;
import com.lacouf.rsbjwt.exception.UserNotFoundException;
import com.lacouf.rsbjwt.mapper.ContractMapper;
import com.lacouf.rsbjwt.model.Adresse;
import com.lacouf.rsbjwt.model.Contract;
import com.lacouf.rsbjwt.model.Employer;
import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.Manager;
import com.lacouf.rsbjwt.model.Role;
import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.model.Student;
import com.lacouf.rsbjwt.model.auth.Credentials;
import com.lacouf.rsbjwt.repository.ContractRepository;
import com.lacouf.rsbjwt.service.dto.ContractDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContractServiceTest {

    private static final String STUDENT_EMAIL = "alex@student.ca";
    private static final String EMPLOYER_EMAIL = "rh@example.com";

    @Mock private ContractRepository contractRepository;
    @Mock private ContractMapper contractMapper;
    @Mock private Authentication authentication;
    @InjectMocks private ContractService service;

    private Contract contract;
    private byte[] signature;

    @BeforeEach
    void setUp() throws Exception {
        Student student = new Student();
        student.setFirstName("Alex");
        student.setLastName("Student");
        student.setCredentials(Credentials.builder().email(STUDENT_EMAIL).password("x").role(Role.STUDENT).build());
        Employer employer = new Employer();
        employer.setCompanyName("Example Company");
        employer.setCredentials(Credentials.builder().email(EMPLOYER_EMAIL).password("x").role(Role.EMPLOYER).build());
        Manager manager = new Manager();
        manager.setFirstName("Morgan");
        manager.setLastName("Manager");

        JobOffer offer = new JobOffer();
        offer.setTitle("Software Developer Intern");
        offer.setDescription("Build and test web applications.");
        offer.setSalary("22");
        offer.setStartingDate(LocalDate.of(2026, 5, 4));
        offer.setDurationInWeeks(12);
        offer.setAdresse(Adresse.builder().numeroCivic("123").rue("Main Street").ville("Montreal")
                .codePostal("H1A 1A1").pays("Canada").build());
        offer.setEmployer(employer);

        JobApplication application = new JobApplication();
        application.setStudent(student);
        application.setJobOffer(offer);
        application.setStatus(Status.AWAITING_SIGNATURES);

        contract = new Contract();
        contract.setJobApplication(application);
        contract.setManager(manager);
        contract.setContent(ContractPdfGenerator.generate(offer, student, employer, manager));
        contract.setSignedByManager(true);
        contract.setStatus(Status.UNSIGNED);

        try (ByteArrayOutputStream imageOutput = new ByteArrayOutputStream()) {
            ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), "png", imageOutput);
            signature = imageOutput.toByteArray();
        }
    }

    private void loggedInAs(String email) {
        when(authentication.getName()).thenReturn(email);
        when(contractRepository.findByIdForSignatory(10L, email)).thenReturn(Optional.of(contract));
    }

    @Test
    void employerSignsOnlyTheirPartOfTheContract() {
        loggedInAs(EMPLOYER_EMAIL);
        byte[] unsignedPdf = contract.getContent();
        when(contractRepository.save(contract)).thenReturn(contract);
        ContractDto expected = ContractDto.builder().id(10L).build();
        when(contractMapper.toDto(contract)).thenReturn(expected);

        ContractDto result = service.signContract(authentication, 10L, signature);

        assertSame(expected, result);
        assertTrue(contract.isSignedByEmployer());
        assertFalse(contract.isSignedByStudent());
        assertNotEquals(unsignedPdf.length, contract.getContent().length);
        assertEquals(contract.getContent().length, contract.getSize());
        verify(contractRepository).save(contract);
    }

    @Test
    void studentSignsOnlyTheirPartOfTheContract() {
        loggedInAs(STUDENT_EMAIL);
        when(contractRepository.save(contract)).thenReturn(contract);

        service.signContract(authentication, 10L, signature);

        assertTrue(contract.isSignedByStudent());
        assertFalse(contract.isSignedByEmployer());
    }

    @Test
    void employerCannotSignBeforeTheManager() {
        contract.setSignedByManager(false);
        loggedInAs(EMPLOYER_EMAIL);

        InvalidStateTransitionException exception = assertThrows(InvalidStateTransitionException.class,
                () -> service.signContract(authentication, 10L, signature));

        assertEquals("errors.contractManagerSignatureRequired", exception.getMessage());
        assertFalse(contract.isSignedByEmployer());
        verify(contractRepository, never()).save(any());
    }

    @Test
    void employerCannotSignTwice() {
        contract.setSignedByEmployer(true);
        loggedInAs(EMPLOYER_EMAIL);

        InvalidStateTransitionException exception = assertThrows(InvalidStateTransitionException.class,
                () -> service.signContract(authentication, 10L, signature));

        assertEquals("errors.contractAlreadySigned", exception.getMessage());
        verify(contractRepository, never()).save(any());
    }

    @Test
    void studentSignatureDoesNotBlockTheEmployer() {
        contract.setSignedByStudent(true);
        loggedInAs(EMPLOYER_EMAIL);
        when(contractRepository.save(contract)).thenReturn(contract);

        service.signContract(authentication, 10L, signature);

        assertTrue(contract.isSignedByEmployer());
    }

    @Test
    void lastSignatureMarksContractAndApplicationAsSigned() {
        contract.setSignedByStudent(true);
        loggedInAs(EMPLOYER_EMAIL);
        when(contractRepository.save(contract)).thenReturn(contract);

        service.signContract(authentication, 10L, signature);

        assertEquals(Status.SIGNED, contract.getStatus());
        assertEquals(Status.CONTRACT_SIGNED, contract.getJobApplication().getStatus());
    }

    @Test
    void signatureThatIsNotTheLastKeepsAwaitingSignatures() {
        loggedInAs(STUDENT_EMAIL);
        when(contractRepository.save(contract)).thenReturn(contract);

        service.signContract(authentication, 10L, signature);

        assertEquals(Status.UNSIGNED, contract.getStatus());
        assertEquals(Status.AWAITING_SIGNATURES, contract.getJobApplication().getStatus());
    }

    @Test
    void contractOfAnotherUserIsNotFound() {
        when(authentication.getName()).thenReturn("autre@example.com");
        when(contractRepository.findByIdForSignatory(10L, "autre@example.com")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.signContract(authentication, 10L, signature));
        assertThrows(UserNotFoundException.class, () -> service.getSignatoryContract(authentication, 10L));
        verify(contractRepository, never()).save(any());
    }
}
