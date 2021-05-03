package com.anyview.entity;


import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class QuestionAndKnowledgePoint implements AnyviewEntity {

	private Long id;

	private Long pid;

	private Long kid;

	private Double weight;

}