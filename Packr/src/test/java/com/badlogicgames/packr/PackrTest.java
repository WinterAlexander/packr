/*
 * Copyright 2020 See AUTHORS file
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.badlogicgames.packr;

import com.badlogicgames.packr.ArchiveUtils.ArchiveType;
import org.apache.commons.compress.archivers.ArchiveException;
import org.apache.commons.compress.compressors.CompressorException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class PackrTest {

	 @Test void verifyEmptyOrCreateOutputFolderCreated (@TempDir Path tempDirectoryPath) throws IOException {
		  Packr packr = new Packr();
		  Path outputPath = tempDirectoryPath.resolve("output");
		  PackrOutput packrOutput = new PackrOutput(outputPath.toFile(), outputPath.toFile());
		  packr.verifyEmptyOrCreateOutputFolder(packrOutput);
		  assertTrue(Files.exists(outputPath));
	 }

	 @Test void verifyEmptyOrCreateOutputFolderEmpty (@TempDir Path tempDirectoryPath) throws IOException {
		  Packr packr = new Packr();
		  Path outputPath = tempDirectoryPath.resolve("output");
		  Files.createDirectories(outputPath);
		  PackrOutput packrOutput = new PackrOutput(outputPath.toFile(), outputPath.toFile());
		  packr.verifyEmptyOrCreateOutputFolder(packrOutput);
		  assertTrue(Files.exists(outputPath));
		  try (Stream<Path> walk = Files.walk(outputPath, 1)) {
				assertEquals(walk.count(), 1);
		  }
	 }

	 @Test void verifyEmptyOrCreateOutputFolderThrowsNotEmpty (@TempDir Path tempDirectoryPath) throws IOException {
		  Packr packr = new Packr();
		  Path outputPath = tempDirectoryPath.resolve("output");
		  Files.createDirectories(outputPath);
		  Path someFileThatIsInOutputDir = outputPath.resolve("someFile.txt");
		  Files.write(someFileThatIsInOutputDir, "Hello world!".getBytes(StandardCharsets.UTF_8));
		  PackrOutput packrOutput = new PackrOutput(outputPath.toFile(), outputPath.toFile());
		  try {
				packr.verifyEmptyOrCreateOutputFolder(packrOutput);
		  } catch (IOException exception) {
				assertTrue(exception.getMessage().contains("is not empty"));
				return;
		  }
		  fail("Should have thrown a not empty exception");
	 }

	 @Test void verifyEmptyOrCreateOutputFolderThrowsIsFile (@TempDir Path tempDirectoryPath) throws IOException {
		  Packr packr = new Packr();
		  Path outputPath = tempDirectoryPath.resolve("output");
		  Files.write(outputPath, "Hello world!".getBytes(StandardCharsets.UTF_8));
		  PackrOutput packrOutput = new PackrOutput(outputPath.toFile(), outputPath.toFile());
		  try {
				packr.verifyEmptyOrCreateOutputFolder(packrOutput);
		  } catch (IOException exception) {
				assertTrue(exception.getMessage().contains("is not a directory"));
				return;
		  }
		  fail("Should have thrown a not empty exception");
	 }

	 @Test void minimizeJreHardRemovesJdkDevelopmentFilesForAllPlatforms (@TempDir Path tempDirectoryPath)
		 throws IOException, ArchiveException, CompressorException {
		  for (PackrConfig.Platform platform : PackrConfig.Platform.values()) {
				Path output = Files.createDirectories(tempDirectoryPath.resolve(platform.desc));
				Path jre = Files.createDirectories(output.resolve("jre"));
				Files.createDirectories(jre.resolve("include"));
				Files.write(jre.resolve("include/jni.h"), new byte[] {1});
				Files.createDirectories(jre.resolve("man/man1"));
				Files.write(jre.resolve("man/man1/java.1"), new byte[] {1});
				Files.createDirectories(jre.resolve("legal/java.base"));
				Files.write(jre.resolve("legal/java.base/LICENSE"), new byte[] {1});
				Files.createDirectories(jre.resolve("lib/server"));
				Files.createDirectories(jre.resolve("bin/server"));
				Files.write(jre.resolve("lib/src.zip"), new byte[] {1});
				Files.write(jre.resolve("lib/ct.sym"), new byte[] {1});
				Files.write(jre.resolve("lib/modules"), new byte[] {1});
				Files.write(jre.resolve("lib/server/classes.jsa"), new byte[] {1});
				Files.write(jre.resolve("lib/server/classes_nocoops.jsa"), new byte[] {1});
				Files.write(jre.resolve("lib/server/keep.txt"), new byte[] {1});
				Files.write(jre.resolve("bin/server/classes.jsa"), new byte[] {1});
				Files.write(jre.resolve("bin/server/classes_nocoops.jsa"), new byte[] {1});
				Files.write(jre.resolve("bin/server/keep.txt"), new byte[] {1});

				PackrConfig config = new PackrConfig();
				config.platform = platform;
				config.minimizeJre = "hard";

				PackrReduce.minimizeJre(output.toFile(), config);

				assertFalse(Files.exists(jre.resolve("include")));
				assertFalse(Files.exists(jre.resolve("man")));
				assertFalse(Files.exists(jre.resolve("lib/src.zip")));
				assertFalse(Files.exists(jre.resolve("lib/ct.sym")));
				assertFalse(Files.exists(jre.resolve("lib/server/classes.jsa")));
				assertFalse(Files.exists(jre.resolve("lib/server/classes_nocoops.jsa")));
				assertFalse(Files.exists(jre.resolve("bin/server/classes.jsa")));
				assertFalse(Files.exists(jre.resolve("bin/server/classes_nocoops.jsa")));
				assertTrue(Files.exists(jre.resolve("legal/java.base/LICENSE")));
				assertTrue(Files.exists(jre.resolve("lib/modules")));
				assertTrue(Files.exists(jre.resolve("lib/server/keep.txt")));
				assertTrue(Files.exists(jre.resolve("bin/server/keep.txt")));
		  }
	 }

	 @Test void removePlatformLibsRemovesForeignLibsInSubdirectories (@TempDir Path tempDirectoryPath)
		 throws IOException, ArchiveException, CompressorException {
		  Path resourcesFolder = Files.createDirectories(tempDirectoryPath.resolve("resources"));
		  Path sourceFolder = Files.createDirectories(tempDirectoryPath.resolve("source"));
		  Path nestedFolder = Files.createDirectories(sourceFolder.resolve("nested/deeper"));
		  Files.write(sourceFolder.resolve("libtop.so"), new byte[] {1});
		  Files.write(sourceFolder.resolve("libtop.dylib"), new byte[] {1});
		  Files.write(sourceFolder.resolve("libtop.dll"), new byte[] {1});
		  Files.write(nestedFolder.resolve("libnested.so"), new byte[] {1});
		  Files.write(nestedFolder.resolve("libnested.dylib"), new byte[] {1});
		  Files.write(nestedFolder.resolve("libnested.dll"), new byte[] {1});
		  Files.write(nestedFolder.resolve("keep.txt"), new byte[] {1});
		  Path jarPath = resourcesFolder.resolve("app.jar");
		  ArchiveUtils.createArchive(ArchiveType.ZIP, sourceFolder, jarPath);

		  PackrConfig config = new PackrConfig();
		  config.platform = PackrConfig.Platform.MacOS;
		  config.removePlatformLibs = Collections.singletonList(jarPath.toString());
		  PackrOutput output = new PackrOutput(tempDirectoryPath.toFile(), resourcesFolder.toFile());

		  PackrReduce.removePlatformLibs(output, config, file -> false);

		  Path extracted = tempDirectoryPath.resolve("extracted");
		  ArchiveUtils.extractArchive(jarPath, extracted);
		  assertFalse(Files.exists(extracted.resolve("libtop.so")));
		  assertFalse(Files.exists(extracted.resolve("libtop.dll")));
		  assertTrue(Files.exists(extracted.resolve("libtop.dylib")));
		  assertFalse(Files.exists(extracted.resolve("nested/deeper/libnested.so")));
		  assertFalse(Files.exists(extracted.resolve("nested/deeper/libnested.dll")));
		  assertTrue(Files.exists(extracted.resolve("nested/deeper/libnested.dylib")));
		  assertTrue(Files.exists(extracted.resolve("nested/deeper/keep.txt")));
	 }
}
