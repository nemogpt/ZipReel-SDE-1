package org.machinecoding.model;

import lombok.Builder;
import lombok.Generated;
import lombok.Getter;

@Builder(toBuilder = true)
public record User(Integer id, String name, String preferredGenre) {
}
