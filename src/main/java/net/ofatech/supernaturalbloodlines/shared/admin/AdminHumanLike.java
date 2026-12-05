package net.ofatech.supernaturalbloodlines.shared.admin;

import java.util.List;

/** What the Admin page offers as the race of a human-like add or remove; any other race is typed as the command. Pure. */
public final class AdminHumanLike {
    public static final List<String> CHOICES = List.of("tensura:slime", "tensura:ghoul", "tensura:human", "tensura:dwarf", "tensura:elf",
            "tensura:merfolk", "tensura:beastfolk");

    private AdminHumanLike() {
    }
}
