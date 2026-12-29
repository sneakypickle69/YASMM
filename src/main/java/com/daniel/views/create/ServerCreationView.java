package com.daniel.views.create;

import com.daniel.components.settings.ServerSettingsMenu;
import com.daniel.models.Server;
import com.daniel.services.server.ServerService;
import com.daniel.utils.docker.AwesomeDockerClient;
import com.daniel.utils.paths.PathUtils;
import com.daniel.utils.ports.PortUtils;
import com.daniel.views.overview.OverviewView;
import com.github.dockerjava.api.DockerClient;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;

import java.io.IOException;
import java.io.Serializable;
import java.lang.module.ModuleDescriptor.Version;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Route("create")
@StyleSheet("views/server-creation-view.css")
public class ServerCreationView extends VerticalLayout {
	TextField serverNameField;
	ServerSettingsMenu settingsMenu;
	Button createButton;
	DockerClient dockerClient;
	private final Binder<ServerDetails> binder = new Binder<>();
	private final ServerService serverService;

    public ServerCreationView(ServerService serverService) {
		this.serverService = serverService;
		initServerNameTextField();
		initServerSettingsMenu();
		initCreateButton();
		initBinder();
		dockerClient = AwesomeDockerClient.buildDockerClient();

        add(serverNameField, settingsMenu, createButton);
    }

	private void initServerSettingsMenu() {
		settingsMenu = new ServerSettingsMenu();
		settingsMenu.addClassName("server-settings-menu");
	}

    private void initServerNameTextField() {
		serverNameField = new TextField("Server Name:");

		serverNameField.addClassName("server-name-text-field");
		serverNameField.setPlaceholder("MyAwesomeServer");
		serverNameField.setValueChangeMode(ValueChangeMode.EAGER);
	}

	private void initCreateButton() {
		createButton = new Button("Create", VaadinIcon.PLUS.create(), _ -> createServer());
		createButton.addClassName("create-button");
	}

	private void initBinder() {
		binder.forField(serverNameField)
				.asRequired("Name is required")
				.withValidator(name -> !name.contains(" "), "Name cannot include space")
				.withValidator(name -> name.matches("[a-zA-Z0-9].*"), "Name can't begin with a special character")
				.withValidator(name -> name.length() >= 2, "Name must be at least two characters")
				.withValidator(name -> name.matches("[a-zA-Z0-9_.-]+"),
						"Name should only contain letters, numbers or . - _")
				.bind(details -> details.name, (details, name) -> details.name = name);

		binder.forField(settingsMenu.getPortField())
				.asRequired("Port is required")
				.withValidator(port -> port >= 1 && port <= 65535, "Port must be between 1 and 65535")
				.bind(details -> details.port, (details, port) -> details.port = port);

		binder.forField(settingsMenu.getDataPathField())
				.withValidator(path -> path.isEmpty() || PathUtils.isValidDataPath(path),
						"Must be a valid absolute folder path, e.g. " + PathUtils.getDefaultDataPath())
				.bind(details -> details.dataPath, (details, path) -> details.dataPath = path);

		ServerDetails details = new ServerDetails();
		details.port = PortUtils.findFreePort();
		details.dataPath = PathUtils.getDefaultDataPath();
		binder.setBean(details);

		binder.addStatusChangeListener(_ -> createButton.setEnabled(binder.isValid()));
		createButton.setEnabled(binder.isValid());
	}

	private void createServer() {
		ServerDetails details = binder.getBean();

		String parentPath = details.dataPath.isEmpty() ? PathUtils.getDefaultDataPath() : details.dataPath;
		String serverDataPath = Path.of(parentPath, details.name).toString();

		if (!createDataFolder(serverDataPath)) {
			return;
		}

		UI ui = UI.getCurrent();
		String name = details.name;
		int port = details.port;
		String image = getImage(settingsMenu.getVersion());
		List<String> environmentVariables = settingsMenu.getEnvironmentVariables();

		Optional<Server> server = serverService.startCreating(name, port, serverDataPath, image, environmentVariables);
		if (server.isEmpty()) {
			Notification.show("A server named " + name + " already exists.", 10000, Notification.Position.BOTTOM_START)
					.addThemeVariants(NotificationVariant.ERROR);
			return;
		}
		Long serverId = server.get().getId();
		settingsMenu.getIcon().ifPresent(icon -> saveIcon(serverDataPath, icon));

		ui.navigate(OverviewView.class);

		Notification.show("Creating server...");

		CompletableFuture.supplyAsync(() -> {
			try {
				return AwesomeDockerClient.createContainer(dockerClient,
						image,
						name,
						25565,
						port,
						serverDataPath,
						environmentVariables
				);
			} catch (InterruptedException e) {
				throw new RuntimeException(e);
			}
		}).whenComplete((containerId, error) -> {
			if (error != null) {
				serverService.markFailed(serverId, error.getMessage());
			} else {
				serverService.markCreated(serverId, containerId);
			}

			ui.access(() -> {
				if (error != null) {
					Notification.show("Could not create " + name + ": " + error.getMessage(), 10000, Notification.Position.BOTTOM_START)
							.addThemeVariants(NotificationVariant.ERROR);
				} else {
					Notification.show("Created " + name, 10000, Notification.Position.BOTTOM_START)
							.addThemeVariants(NotificationVariant.SUCCESS);
				}
			});
		});
	}

	private static String getImage(String minecraftVersion) {
		Version version = Version.parse(minecraftVersion);
		String tag = "java8";
		if (version.compareTo(Version.parse("26.1")) >= 0) {
			tag = "latest";
		} else if (version.compareTo(Version.parse("1.20.5")) >= 0) {
			tag = "java21";
		} else if (version.compareTo(Version.parse("1.17")) >= 0) {
			tag = "java17";
		}
		return "itzg/minecraft-server:" + tag;
	}

	private void saveIcon(String dataPath, byte[] icon) {
		try {
			Files.write(Path.of(dataPath, "server-icon.png"), icon);
		} catch (IOException e) {
			Notification.show("Could not save the server icon.", 10000, Notification.Position.BOTTOM_START)
					.addThemeVariants(NotificationVariant.ERROR);
		}
	}

	private boolean createDataFolder(String path) {
		try {
			PathUtils.createFolder(path);
			return true;
		} catch (AccessDeniedException e) {
			Notification.show("No permission to create " + path + ". Create it yourself or choose another folder.", 10000, Notification.Position.BOTTOM_START)
					.addThemeVariants(NotificationVariant.ERROR);
		} catch (IOException e) {
			Notification.show("Could not create " + path + ". Choose another folder.", 10000, Notification.Position.BOTTOM_START)
					.addThemeVariants(NotificationVariant.ERROR);
		}
		return false;
	}

	private static class ServerDetails implements Serializable {
		private String name = "";
		private int port;
		private String dataPath = "";
	}
}
