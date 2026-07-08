package org.project.komatoroproductivity.dto.response.tomatoSession;

import org.project.komatoroproductivity.model.TomatoType;

public record TomatoSessionRecommendation(
        TomatoType type
){
    public TomatoSessionRecommendation(TomatoType type) {
        this.type = type;
    }
}

