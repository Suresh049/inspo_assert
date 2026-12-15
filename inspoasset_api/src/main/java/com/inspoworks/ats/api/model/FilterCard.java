package com.inspoworks.ats.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_filter_card")
public class FilterCard {
	@Id
	@Column(name = "id")
	private String id; 
	
	@Column(name = "label")
	private String label;
	
	@Column(name = "name")
	private String name;
	
	@Column(name = "value")
	private String value;
	
	@Column(name = "footer")
	private String footer;
	
	@Column(name = "icon")
	private String icon;
	
	@Column(name = "show")
	private boolean show;
	
	@Column(name = "orders")
	private int order;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getLabel() {
		return label;
	}

	public void setLabel(String label) {
		this.label = label;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getValue() {
		return value;
	}

	public void setValue(String value) {
		this.value = value;
	}

	public String getFooter() {
		return footer;
	}

	public void setFooter(String footer) {
		this.footer = footer;
	}

	public String getIcon() {
		return icon;
	}

	public void setIcon(String icon) {
		this.icon = icon;
	}

	public boolean isShow() {
		return show;
	}

	public void setShow(boolean show) {
		this.show = show;
	}

	public int getOrder() {
		return order;
	}

	public void setOrder(int order) {
		this.order = order;
	}

	public FilterCard() {
	}

	public FilterCard(String id, String label, String name, String value, String footer, String icon, boolean show, int order) {
		this.id = id;
		this.label = label;
		this.name = name;
		this.value = value;
		this.footer = footer;
		this.icon = icon;
		this.show = show;
		this.order = order;
	}

	@Override
	public String toString() {
		return "FilterCard{" +
				"id='" + id + '\'' +
				", label='" + label + '\'' +
				", name='" + name + '\'' +
				", value='" + value + '\'' +
				", show=" + show +
				", order=" + order +
				'}';
	}
	
}

