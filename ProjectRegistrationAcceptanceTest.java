import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectRegistrationAcceptanceTest {

    private static final String PROJECT_NAME = "Book Borrowing System";
    private static final String FIRST_STUDENT_ID = "123456782";
    private static final String PARTNER_ID = "234567899";
    private static final String SUPERVISOR_NAME = "Dr. Yael Cohen";

    private ProjectSystem projectSystem;

    @BeforeEach
    void setUp() {
        projectSystem = new StubProjectSystem();
    }

    @Test
    void registersBothStudentsAndReturnsAccessCode() {
        // Arrange
        projectSystem.prepareEligiblePairForApprovedProject(
                PROJECT_NAME, FIRST_STUDENT_ID, PARTNER_ID, SUPERVISOR_NAME);

        // Act
        RegistrationResult result = projectSystem.registerForProject(
                PROJECT_NAME, FIRST_STUDENT_ID, PARTNER_ID, SUPERVISOR_NAME);

        // Assert
        assertNotNull(result);
        assertTrue(projectSystem.isRegistered(PROJECT_NAME, FIRST_STUDENT_ID));
        assertTrue(projectSystem.isRegistered(PROJECT_NAME, PARTNER_ID));

        String accessCode = result.accessCode();
        assertNotNull(accessCode);
        assertFalse(accessCode.isBlank());
    }

    @Test
    void rejectsRegistrationWhenPartnerIdIsMissingAndAllowsRetry() {
        // Arrange
        projectSystem.prepareEligiblePairForApprovedProject(
                PROJECT_NAME, FIRST_STUDENT_ID, PARTNER_ID, SUPERVISOR_NAME);

        // Act: Submit with an empty partner ID.
        RegistrationResult result = projectSystem.registerForProject(
                PROJECT_NAME, FIRST_STUDENT_ID, "", SUPERVISOR_NAME);

        // Assert: Verify that neither student was registered.
        assertNotNull(result);
        assertEquals("Partner ID is required.", result.errorMessage());
        assertNull(result.accessCode());
        assertFalse(projectSystem.isRegistered(PROJECT_NAME, FIRST_STUDENT_ID));
        assertFalse(projectSystem.isRegistered(PROJECT_NAME, PARTNER_ID));

        // Act: Retry with the partner ID filled in.
        RegistrationResult retryResult = projectSystem.registerForProject(
                PROJECT_NAME, FIRST_STUDENT_ID, PARTNER_ID, SUPERVISOR_NAME);

        // Assert: Verify that the corrected registration succeeds.
        assertNotNull(retryResult);
        assertTrue(projectSystem.isRegistered(PROJECT_NAME, FIRST_STUDENT_ID));
        assertTrue(projectSystem.isRegistered(PROJECT_NAME, PARTNER_ID));

        String accessCode = retryResult.accessCode();
        assertNotNull(accessCode);
        assertFalse(accessCode.isBlank());
    }

    @Test
    void rejectsRegistrationWhenSavingIsUnavailable() {
        // Arrange
        projectSystem.prepareEligiblePairForApprovedProject(
                PROJECT_NAME, FIRST_STUDENT_ID, PARTNER_ID, SUPERVISOR_NAME);
        projectSystem.makeRegistrationSavingUnavailable();

        // Act
        RegistrationResult result = projectSystem.registerForProject(
                PROJECT_NAME, FIRST_STUDENT_ID, PARTNER_ID, SUPERVISOR_NAME);

        // Assert
        assertNotNull(result);
        assertEquals(
                "Registration cannot be completed right now.",
                result.errorMessage());
        assertNull(result.accessCode());
        assertFalse(projectSystem.isRegistered(PROJECT_NAME, FIRST_STUDENT_ID));
        assertFalse(projectSystem.isRegistered(PROJECT_NAME, PARTNER_ID));
    }

    @Test
    void rejectsProposalWithInvalidEmailAndAllowsRetry() {
        // Arrange
        String description = "A system that tracks books borrowed from the library";
        int hours = 120;
        String firstName = "Noa";
        String lastName = "Levi";
        String invalidEmail = "noa.levi.example.com";
        String validEmail = "noa.levi@example.com";
        String phoneNumber = "0505550100";
        String organization = "Sapir Academic College";

        assertFalse(projectSystem.isProposalSubmitted(PROJECT_NAME));

        // Act: Submit with an invalid email address.
        ProposalResult result = projectSystem.submitProjectProposal(
                PROJECT_NAME, description, hours, firstName, lastName,
                invalidEmail, phoneNumber, organization);

        // Assert: Verify that the email field was flagged and the proposal was not saved.
        assertNotNull(result);
        assertEquals("email", result.invalidField());
        assertNull(result.projectCode());
        assertFalse(projectSystem.isProposalSubmitted(PROJECT_NAME));

        // Act: Retry with the corrected email address.
        ProposalResult retryResult = projectSystem.submitProjectProposal(
                PROJECT_NAME, description, hours, firstName, lastName,
                validEmail, phoneNumber, organization);

        // Assert: Verify that the corrected proposal was saved.
        assertNotNull(retryResult);
        String projectCode = retryResult.projectCode();
        assertNotNull(projectCode);
        assertFalse(projectCode.isBlank());
        assertTrue(projectSystem.isProposalSubmitted(PROJECT_NAME));
    }

    interface ProjectSystem {
        // Prepare two eligible, unassigned students and an approved project.
        // The supervisor has consented and has three existing assignments.
        void prepareEligiblePairForApprovedProject(
                String projectName, String student1Id, String student2Id,
                String supervisorName);

        void makeRegistrationSavingUnavailable();

        RegistrationResult registerForProject(
                String projectName, String student1Id, String student2Id,
                String supervisorName);

        boolean isRegistered(String projectName, String studentId);

        ProposalResult submitProjectProposal(
                String projectName, String description, int hours,
                String firstName, String lastName, String email,
                String phoneNumber, String organization);

        boolean isProposalSubmitted(String projectName);
    }

    interface RegistrationResult {
        String accessCode();
        String errorMessage();
    }

    interface ProposalResult {
        String projectCode();
        String invalidField();
    }

    private static class StubProjectSystem implements ProjectSystem {
        private final Set<String> registeredStudentIds = new HashSet<>();
        private final Set<String> submittedProjectNames = new HashSet<>();

        private String approvedProjectName;
        private String eligibleStudent1Id;
        private String eligibleStudent2Id;
        private String consentingSupervisorName;
        private boolean registrationSavingUnavailable;

        @Override
        public void prepareEligiblePairForApprovedProject(
                String projectName, String student1Id, String student2Id,
                String supervisorName) {
            approvedProjectName = projectName;
            eligibleStudent1Id = student1Id;
            eligibleStudent2Id = student2Id;
            consentingSupervisorName = supervisorName;
            registeredStudentIds.clear();
            registrationSavingUnavailable = false;
        }

        @Override
        public void makeRegistrationSavingUnavailable() {
            registrationSavingUnavailable = true;
        }

        @Override
        public RegistrationResult registerForProject(
                String projectName, String student1Id, String student2Id,
                String supervisorName) {
            if (student2Id.isBlank()) {
                return registrationResult(null, "Partner ID is required.");
            }

            if (!projectName.equals(approvedProjectName)
                    || !student1Id.equals(eligibleStudent1Id)
                    || !student2Id.equals(eligibleStudent2Id)
                    || !supervisorName.equals(consentingSupervisorName)) {
                throw new IllegalArgumentException(
                        "Registration does not match the prepared test scenario.");
            }

            if (registrationSavingUnavailable) {
                return registrationResult(
                        null, "Registration cannot be completed right now.");
            }

            registeredStudentIds.add(student1Id);
            registeredStudentIds.add(student2Id);
            return registrationResult("ACCESS-001", null);
        }

        @Override
        public boolean isRegistered(String projectName, String studentId) {
            return projectName.equals(approvedProjectName)
                    && registeredStudentIds.contains(studentId);
        }

        @Override
        public ProposalResult submitProjectProposal(
                String projectName, String description, int hours,
                String firstName, String lastName, String email,
                String phoneNumber, String organization) {
            if (!email.contains("@")) {
                return proposalResult(null, "email");
            }

            submittedProjectNames.add(projectName);
            return proposalResult("PROJECT-001", null);
        }

        @Override
        public boolean isProposalSubmitted(String projectName) {
            return submittedProjectNames.contains(projectName);
        }

        private RegistrationResult registrationResult(
                String accessCode, String errorMessage) {
            return new RegistrationResult() {
                @Override
                public String accessCode() {
                    return accessCode;
                }

                @Override
                public String errorMessage() {
                    return errorMessage;
                }
            };
        }

        private ProposalResult proposalResult(
                String projectCode, String invalidField) {
            return new ProposalResult() {
                @Override
                public String projectCode() {
                    return projectCode;
                }

                @Override
                public String invalidField() {
                    return invalidField;
                }
            };
        }
    }
}