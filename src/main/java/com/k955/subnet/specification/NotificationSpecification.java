package com.k955.subnet.specification;

import com.k955.subnet.entity.Notification;
import com.k955.subnet.enums.Notification.Type;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class NotificationSpecification {

    public static Specification<Notification> filterBy(UUID userId, Type type) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(
                    cb.equal(
                            root.get("recipient").get("id"), userId
                    )
            );

            if(type != null) {
                predicates.add(
                        cb.equal(
                                root.get("type"), type
                        )
                );
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

}
