package com.daniel.components.addons;

import com.daniel.models.AddonType;
import com.daniel.services.create.ModrinthService;
import com.daniel.services.create.ModrinthService.Project;
import com.daniel.services.create.ModrinthService.ProjectFile;
import com.daniel.services.create.ModrinthService.ProjectPage;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.server.streams.UploadHandler;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.zip.ZipFile;

@StyleSheet("components/addon-picker.css")
public class AddonPicker extends Div {
	private static final int MAX_UPLOAD_SIZE = 200 * 1024 * 1024;

	private final AddonType type;
	private final ModrinthService modrinthService;
	private final TextField search = new TextField();
	private final Div results = new Div();
	private final Button moreButton = new Button("Load more", _ -> loadResults(true));
	private final H3 addedTitle = new H3();
	private final Div added = new Div();
	private final Upload upload;
	private final Map<String, Button> addButtons = new HashMap<>();
	private final Map<Project, List<ProjectFile>> selectedProjects = new LinkedHashMap<>();
	private final Map<String, Path> uploads = new LinkedHashMap<>();
	private final List<String> installedFiles;
	private final Set<String> removedFiles = new LinkedHashSet<>();
	private final Set<String> loadingProjects = new HashSet<>();
	private String minecraftVersion;
	private int searchRequest;
	private int resultCount;

	public AddonPicker(AddonType type, ModrinthService modrinthService) {
		this(type, modrinthService, List.of());
	}

	public AddonPicker(AddonType type, ModrinthService modrinthService, List<String> installedFiles) {
		this.type = type;
		this.installedFiles = new ArrayList<>(installedFiles);
		this.modrinthService = modrinthService;

		search.setPlaceholder("Search " + type.getFolder() + " on Modrinth");
		search.setAriaLabel("Search " + type.getFolder());
		search.setPrefixComponent(VaadinIcon.SEARCH.create());
		search.setClearButtonVisible(true);
		search.setValueChangeMode(ValueChangeMode.LAZY);
		search.addValueChangeListener(_ -> loadResults(false));

		upload = createUpload();
		results.addClassName("addon-picker-list");
		added.addClassName("addon-picker-list");
		Div browser = new Div(new H3(type.getTitle()), search, results);
		Div addedHeader = new Div(addedTitle, upload);
		addedHeader.addClassName("addon-picker-added-header");
		Div selection = new Div(addedHeader, added);

		addClassName("addon-picker");
		add(browser, selection);
		renderAdded();
	}

	public AddonType getType() {
		return type;
	}

	public void setMinecraftVersion(String version) {
		if (version.equals(minecraftVersion)) {
			return;
		}
		minecraftVersion = version;
		loadResults(false);
		List.copyOf(selectedProjects.keySet()).forEach(this::loadFiles);
	}

	public boolean isLoading() {
		return !loadingProjects.isEmpty();
	}

	public Collection<ProjectFile> getFiles() {
		return selectedProjects.values().stream()
				.flatMap(List::stream)
				.collect(Collectors.toMap(ProjectFile::projectId, file -> file, (first, _) -> first, LinkedHashMap::new))
				.values();
	}

	public Map<String, Path> getUploads() {
		return Map.copyOf(uploads);
	}

	public Set<String> getRemovedFiles() {
		return Set.copyOf(removedFiles);
	}

	public boolean isChanged() {
		return !selectedProjects.isEmpty() || !uploads.isEmpty() || !removedFiles.isEmpty();
	}

	private Upload createUpload() {
		Button uploadButton = new Button("Upload own " + type.getSingular(), VaadinIcon.PLUS.create());
		uploadButton.addThemeVariants(ButtonVariant.PRIMARY, ButtonVariant.SMALL);

		Upload result = new Upload(UploadHandler.toTempFile((metadata, file) -> addUpload(metadata.fileName(), file)));
		result.setUploadButton(uploadButton);
		result.setDropAllowed(false);
		result.setAcceptedFileExtensions(".jar");
		result.setMaxFileSize(MAX_UPLOAD_SIZE);
		result.addFileRejectedListener(event -> showError(event.getErrorMessage()));
		return result;
	}

	private void addUpload(String fileName, File file) {
		upload.clearFileList();
		file.deleteOnExit();
		if (!ModrinthService.isValidFileName(fileName) || !isAddon(file)) {
			file.delete();
			showError(fileName + " is not a valid " + type.getSingular() + " for this server software.");
			return;
		}
		deleteUpload(fileName);
		uploads.put(fileName, file.toPath());
		renderAdded();
	}

	private boolean isAddon(File file) {
		try (ZipFile jar = new ZipFile(file)) {
			return type.getDescriptorFiles().stream().anyMatch(name -> jar.getEntry(name) != null);
		} catch (IOException e) {
			return false;
		}
	}

	private void deleteUpload(String fileName) {
		Path file = uploads.remove(fileName);
		if (file != null) {
			file.toFile().delete();
		}
	}

	private void loadResults(boolean more) {
		int request = ++searchRequest;
		int offset = more ? resultCount : 0;
		String version = minecraftVersion;
		String query = search.getValue().strip();
		moreButton.setEnabled(false);
		if (!more) {
			addButtons.clear();
			showMessage(results, "Loading " + type.getFolder() + "...");
		}

		UI ui = UI.getCurrent();
		CompletableFuture.supplyAsync(() -> modrinthService.search(type, version, query, offset))
				.whenComplete((page, error) -> ui.access(() -> {
					if (request == searchRequest) {
						showResults(page, error, offset);
					}
				}));
	}

	private void showResults(ProjectPage page, Throwable error, int offset) {
		moreButton.setEnabled(true);
		if (error != null) {
			if (offset == 0) {
				showMessage(results, getMessage(error));
			} else {
				showError(getMessage(error));
			}
			return;
		}

		if (offset == 0) {
			results.removeAll();
		}
		results.remove(moreButton);
		page.projects().forEach(project -> results.add(createResult(project)));
		resultCount = offset + page.projects().size();
		if (resultCount == 0) {
			showMessage(results, "No " + type.getFolder() + " found for Minecraft " + minecraftVersion);
		} else if (resultCount < page.total() && !page.projects().isEmpty()) {
			results.add(moreButton);
		}
	}

	private Div createResult(Project project) {
		Button addButton = new Button(VaadinIcon.DOWNLOAD_ALT.create(), _ -> loadFiles(project));
		addButton.addThemeVariants(ButtonVariant.PRIMARY, ButtonVariant.SUCCESS);
		addButtons.put(project.id(), addButton);
		updateAddButton(project);
		return createRow(createIcon(project.iconUrl()), project.title(), project.description(), addButton);
	}

	private void updateAddButton(Project project) {
		Button button = addButtons.get(project.id());
		if (button == null) {
			return;
		}
		boolean isAdded = selectedProjects.containsKey(project);
		String text = isAdded ? project.title() + " is added" : "Add " + project.title();
		button.setIcon(isAdded ? VaadinIcon.CHECK.create() : VaadinIcon.DOWNLOAD_ALT.create());
		button.setEnabled(!isAdded && !loadingProjects.contains(project.id()));
		button.setTooltipText(text);
		button.setAriaLabel(text);
	}

	private void loadFiles(Project project) {
		String version = minecraftVersion;
		loadingProjects.add(project.id());
		updateAddButton(project);

		UI ui = UI.getCurrent();
		CompletableFuture.supplyAsync(() -> modrinthService.findFiles(type, version, project))
				.whenComplete((files, error) -> ui.access(() -> {
					if (!version.equals(minecraftVersion)) {
						if (!selectedProjects.containsKey(project)) {
							loadFiles(project);
						}
						return;
					}
					loadingProjects.remove(project.id());
					if (error == null) {
						selectedProjects.put(project, files);
					} else {
						selectedProjects.remove(project);
						showError("Could not add " + project.title() + ": " + getMessage(error));
					}
					updateAddButton(project);
					renderAdded();
				}));
	}

	private void renderAdded() {
		added.removeAll();
		addedTitle.setText("Added (" + (selectedProjects.size() + uploads.size() + installedFiles.size()) + ")");
		selectedProjects.forEach((project, files) -> {
			String dependencies = files.stream()
					.filter(file -> !file.projectId().equals(project.id()))
					.map(ProjectFile::title)
					.collect(Collectors.joining(", "));
			added.add(createRow(createIcon(project.iconUrl()), project.title(), dependencies.isEmpty() ? "" : "Also adds " + dependencies,
					createRemoveButton(project.title(), () -> {
						selectedProjects.remove(project);
						updateAddButton(project);
					})));
		});
		new ArrayList<>(uploads.keySet()).forEach(fileName -> added.add(createRow(createIcon(""), fileName, "Own file",
				createRemoveButton(fileName, () -> deleteUpload(fileName)))));
		List.copyOf(installedFiles).forEach(fileName -> added.add(createRow(createIcon(""), fileName, "Installed",
				createRemoveButton(fileName, () -> {
					installedFiles.remove(fileName);
					removedFiles.add(fileName);
				}))));
		if (selectedProjects.isEmpty() && uploads.isEmpty() && installedFiles.isEmpty()) {
			showMessage(added, "The " + type.getFolder() + " you add show up here.");
		}
	}

	private Button createRemoveButton(String name, Runnable action) {
		Button button = new Button(VaadinIcon.CLOSE_SMALL.create(), _ -> {
			action.run();
			renderAdded();
		});
		button.addThemeVariants(ButtonVariant.ERROR);
		button.setTooltipText("Remove " + name);
		button.setAriaLabel("Remove " + name);
		return button;
	}

	private Component createIcon(String url) {
		if (!url.startsWith("https://")) {
			Div placeholder = new Div(VaadinIcon.PUZZLE_PIECE.create());
			placeholder.addClassName("addon-picker-icon");
			return placeholder;
		}
		Image image = new Image(url, "");
		image.addClassName("addon-picker-icon");
		image.getElement().setAttribute("loading", "lazy");
		return image;
	}

	private Div createRow(Component icon, String title, String description, Button button) {
		Span name = new Span(title);
		name.addClassName("addon-picker-name");
		Span text = new Span(description);
		text.addClassName("addon-picker-description");
		text.setTitle(description);
		Div info = new Div(name, text);
		info.addClassName("addon-picker-info");
		Div row = new Div(icon, info, button);
		row.addClassName("addon-picker-row");
		return row;
	}

	private void showMessage(Div list, String text) {
		Span message = new Span(text);
		message.addClassName("addon-picker-message");
		list.removeAll();
		list.add(message);
	}

	private String getMessage(Throwable error) {
		return error.getCause() == null ? error.getMessage() : error.getCause().getMessage();
	}

	private void showError(String message) {
		Notification.show(message, 10000, Notification.Position.BOTTOM_START).addThemeVariants(NotificationVariant.ERROR);
	}
}
