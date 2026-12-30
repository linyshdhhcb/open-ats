package org.openats.modules.offer.api;

import java.util.List;

/** Minimal current-user projection. No compensation, resume or contact data. */
public interface ReviewQueue {
    record Summary(long offerId, int roundNo, long taskVersion, long contentVersion, String title) {}
    List<Summary> currentReviews(Long company);
}
