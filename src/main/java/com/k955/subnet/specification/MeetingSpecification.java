package com.k955.subnet.specification;

import com.k955.subnet.entity.Meeting;
import com.k955.subnet.enums.Meeting.MeetingStatus;
import com.k955.subnet.enums.Meeting.MeetingType;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MeetingSpecification {

    public static Specification<Meeting> filterBy(
            UUID workspaceId,
            MeetingStatus status,
            MeetingType meetingType,
            Instant from,
            Instant to
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("workspace").get("id"), workspaceId));

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (meetingType != null) {
                predicates.add(cb.equal(root.get("meetingType"), meetingType));
            }
            if (from != null || to != null) {
                Expression<Instant> effectiveTime = cb.coalesce(
                        root.get("scheduledAt"),
                        cb.coalesce(root.get("startedAt"), root.get("createdAt"))
                );
                if (from != null) {
                    predicates.add(cb.greaterThanOrEqualTo(effectiveTime, from));
                }
                if (to != null) {
                    predicates.add(cb.lessThanOrEqualTo(effectiveTime, to));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
