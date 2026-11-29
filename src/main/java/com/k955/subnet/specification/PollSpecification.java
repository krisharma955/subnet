package com.k955.subnet.specification;

import com.k955.subnet.entity.Poll;
import com.k955.subnet.enums.Poll.Status;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PollSpecification {

    public static Specification<Poll> filterBy(UUID channelId, Status status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(
                    cb.equal(
                            root.get("channel").get("id"), channelId
                    )
            );

            if(status != null) {
                predicates.add(
                        cb.equal(
                                root.get("status"), status
                        )
                );
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

}
