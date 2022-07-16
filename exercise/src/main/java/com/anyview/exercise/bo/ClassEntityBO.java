package com.anyview.exercise.bo;

import com.anyview.entity.ClassEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClassEntityBO {

    private ClassEntity classEntity;

    private Long onlineTime;

}
