package com.anyview.dto;

//卷面分评分条件
public class PaperScore {
	//未完成一道题目得分
	private float lowScore;

	//完成一道题目得分
	private float highScore;

	private Long[] ids;

	public PaperScore(
			float lowScore,
			float highScore,
			Long[] ids
	) {
		this.lowScore = lowScore;
		this.highScore = highScore;
		this.ids = ids;
	}

	public PaperScore() {
	}


	public float getLowScore() {
		return this.lowScore;
	}

	public float getHighScore() {
		return this.highScore;
	}

	public Long[] getIds() {
		return this.ids;
	}

	public void setLowScore(float lowScore) {
		this.lowScore = lowScore;
	}

	public void setHighScore(float highScore) {
		this.highScore = highScore;
	}

	public void setIds(Long[] ids) {
		this.ids = ids;
	}

	public boolean equals(final Object o) {
		if (o == this) return true;
		if (!(o instanceof PaperScore)) return false;
		final PaperScore other = (PaperScore) o;
		if (!other.canEqual((Object) this)) return false;
		if (Float.compare(this.getLowScore(), other.getLowScore()) != 0) return false;
		if (Float.compare(this.getHighScore(), other.getHighScore()) != 0) return false;
		if (!java.util.Arrays.deepEquals(this.getIds(), other.getIds())) return false;
		return true;
	}

	protected boolean canEqual(final Object other) {
		return other instanceof PaperScore;
	}

	public int hashCode() {
		final int PRIME = 59;
		int result = 1;
		result = result * PRIME + Float.floatToIntBits(this.getLowScore());
		result = result * PRIME + Float.floatToIntBits(this.getHighScore());
		result = result * PRIME + java.util.Arrays.deepHashCode(this.getIds());
		return result;
	}

	public String toString() {
		return "PaperScore(lowScore=" + this.getLowScore() + ", highScore=" + this.getHighScore() + ", ids=" + java.util.Arrays.deepToString(this.getIds()) + ")";
	}
}
