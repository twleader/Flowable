package com.example.insurance.nb.security;

import java.util.Set;
import com.example.insurance.nb.NewBusinessWorkflow.Actor;

public interface CurrentUserProvider {
    User current();

    record User(Actor actor, String name, String branch, boolean machine) {
        public static User person(String id, String name, String branch, Set<String> roles) {
            if (!Set.of("/north", "/south").contains(branch)) throw new SecurityException();
            return new User(new Actor(id, roles), name, branch, false);
        }
        public void require(String role) {
            if (!actor.groups().contains(role)) throw new SecurityException();
        }
        public User human() {
            if (machine) throw new SecurityException();
            return this;
        }
    }
}
