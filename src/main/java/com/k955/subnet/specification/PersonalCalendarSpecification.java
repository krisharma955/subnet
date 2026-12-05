package com.k955.subnet.specification;

import com.k955.subnet.entity.CalendarEvent;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PersonalCalendarSpecification {

    public static Specification<CalendarEvent> filterBy(
            UUID personalOwnerId
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(
                    cb.equal(
                            root.get("createdBy").get("id"), personalOwnerId
                    )
            );

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

}
