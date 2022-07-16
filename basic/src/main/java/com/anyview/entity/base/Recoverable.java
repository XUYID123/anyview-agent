package com.anyview.entity.base;

import com.anyview.entity.AnyviewEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

/**
 * @author pyc
 * @date 2021/1/25 20:13
 */
@Data
public abstract class Recoverable implements AnyviewEntity {

	protected Boolean enabled = true;

	@JsonIgnore
	public final Boolean getEnabled() {
		return enabled;
	}
}
