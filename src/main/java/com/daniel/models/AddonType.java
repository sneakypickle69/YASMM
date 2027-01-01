package com.daniel.models;

import java.util.List;

public enum AddonType {
	MOD("Mods", "mod", "mods", List.of("fabric"), List.of("fabric.mod.json")),
	PLUGIN("Plugins", "plugin", "plugins", List.of("purpur", "paper", "spigot", "bukkit"), List.of("plugin.yml", "paper-plugin.yml"));

	private final String title;
	private final String singular;
	private final String folder;
	private final List<String> loaders;
	private final List<String> descriptorFiles;

	AddonType(String title, String singular, String folder, List<String> loaders, List<String> descriptorFiles) {
		this.title = title;
		this.singular = singular;
		this.folder = folder;
		this.loaders = loaders;
		this.descriptorFiles = descriptorFiles;
	}

	public String getTitle() {
		return title;
	}

	public String getSingular() {
		return singular;
	}

	public String getFolder() {
		return folder;
	}

	public List<String> getLoaders() {
		return loaders;
	}

	public List<String> getDescriptorFiles() {
		return descriptorFiles;
	}
}
