package org.machinecoding.model;

import lombok.Builder;

@Builder(toBuilder = true)
public record Movie(Integer id, String title, String Genre, int releaseYear, Double rating) {
}
