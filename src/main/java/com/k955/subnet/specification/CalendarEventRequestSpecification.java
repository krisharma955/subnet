package com.k955.subnet.specification;

import com.k955.subnet.entity.CalendarEventRequest;
import com.k955.subnet.enums.Calendar.RequestStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CalendarEventRequestSpecification {

    public static Specification<CalendarEventRequest> filterBy(UUID workspaceId, RequestStatus requestStatus) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(
                    cb.equal(
                            root.get("workspace").get("id"), workspaceId
                    )
            );

            predicates.add(
                    cb.equal(
                            root.get("requestStatus"), requestStatus
                    )
            );

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

}
