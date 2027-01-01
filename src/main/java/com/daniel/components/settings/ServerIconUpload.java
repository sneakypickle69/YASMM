package com.daniel.components.settings;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import com.vaadin.flow.server.streams.UploadHandler;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

@StyleSheet("components/server-icon-upload.css")
public class ServerIconUpload extends Div {
	private static final String DEFAULT_ICON = "images/default-server-icon.png";
	private static final int ICON_SIZE = 64;
	private static final int MAX_FILE_SIZE = 5 * 1024 * 1024;

	private final Optional<Path> currentIcon;
	private final Image preview = new Image(DEFAULT_ICON, "Server icon preview");
	private final Upload upload = new Upload(UploadHandler.inMemory((_, data) -> setIcon(data)));
	private byte[] icon;

	public ServerIconUpload(Optional<Path> currentIcon) {
		this.currentIcon = currentIcon;
		showCurrentIcon();
		addClassName("server-icon-upload");
		preview.addClassName("server-icon-preview");

		upload.setMaxFiles(1);
		upload.setMaxFileSize(MAX_FILE_SIZE);
		upload.setAcceptedMimeTypes("image/png", "image/jpeg", "image/gif", "image/bmp");
		upload.addFileRejectedListener(event -> showError(event.getErrorMessage()));
		upload.addFileRemovedListener(_ -> removeIcon());

		Div content = new Div(preview, upload);
		content.addClassName("server-icon-upload-content");
		add(new Span("Server Icon"), content);
	}

	public Optional<byte[]> getIcon() {
		return Optional.ofNullable(icon);
	}

	private void setIcon(byte[] data) {
		try {
			icon = createIcon(data);
			byte[] previewData = icon;
			preview.setSrc(DownloadHandler.fromInputStream(_ -> new DownloadResponse(
					new ByteArrayInputStream(previewData), "server-icon.png", "image/png", previewData.length)).inline());
		} catch (IOException e) {
			upload.clearFileList();
			removeIcon();
			showError("This file is not a valid image.");
		}
	}

	private void removeIcon() {
		icon = null;
		showCurrentIcon();
	}

	private void showCurrentIcon() {
		currentIcon.ifPresentOrElse(
				path -> preview.setSrc(DownloadHandler.forFile(path.toFile()).inline()),
				() -> preview.setSrc(DEFAULT_ICON));
	}

	private void showError(String message) {
		Notification.show(message, 10000, Notification.Position.BOTTOM_START)
				.addThemeVariants(NotificationVariant.ERROR);
	}

	private static byte[] createIcon(byte[] data) throws IOException {
		BufferedImage source = ImageIO.read(new ByteArrayInputStream(data));
		if (source == null) {
			throw new IOException("Unsupported image format");
		}

		int size = Math.min(source.getWidth(), source.getHeight());
		BufferedImage square = source.getSubimage(
				(source.getWidth() - size) / 2, (source.getHeight() - size) / 2, size, size);
		BufferedImage result = new BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = result.createGraphics();
		graphics.drawImage(square.getScaledInstance(ICON_SIZE, ICON_SIZE, java.awt.Image.SCALE_AREA_AVERAGING), 0, 0, null);
		graphics.dispose();

		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(result, "png", output);
		return output.toByteArray();
	}
}
