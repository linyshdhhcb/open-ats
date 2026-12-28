package org.openats.modules.opening.api;

public interface PublicOpenings {
    record Job(Long publication, String companyName, String title) {}
    java.util.List<Job> referralJobs(Long actor);
    record Form(Long publicationId, String title, String category, java.util.List<String> requiredFields,
                boolean resumeOptional) {}
    record Intake(Long openingId, Long flowRevisionId, Long ownerId, Long assignmentId, Form form) {}
    Intake intake(long company, long publicationId, boolean lock);
    Long acceptingCompany(long publicationId);
}
