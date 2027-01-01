/*
 * Copyright (C) 2015-2016 Willi Ye <williye97@gmail.com>
 *
 * This file is part of Kernel Adiutor.
 *
 * Kernel Adiutor is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Kernel Adiutor is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Kernel Adiutor.  If not, see <http://www.gnu.org/licenses/>.
 *
 */
package com.venny.kerneltune.utils.root;

import com.topjohnwu.superuser.nio.FileSystemManager;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Created by willi on 30.12.15.
 */
public class RootFile {

    private final String mFile;
    private final RootUtils.SU mSU;

    public RootFile(String file) {
        mFile = file;
        mSU = RootUtils.getSU();
    }

    public RootFile(String file, RootUtils.SU su) {
        mFile = file;
        mSU = su;
    }

    public String getName() {
        return new File(mFile).getName();
    }

    public void mkdir() {
        FileSystemManager fs = RootUtils.getRemoteFileSystem();
        if (fs != null) {
            fs.getFile(mFile).mkdirs();
            return;
        }
        mSU.runCommand("mkdir -p " + RootUtils.shellQuote(mFile));
    }

    public void cp(String path) {
        mSU.runCommand("cp -r " + RootUtils.shellQuote(mFile) + " " + RootUtils.shellQuote(path));
    }

    public void write(String text, boolean append) {
        String op = append ? ">>" : ">";
        String quotedFile = RootUtils.shellQuote(mFile);
        String delimiter = "VENNYKT_EOF";
        while (text.contains(delimiter)) {
            delimiter += "_";
        }
        mSU.runCommand("cat << '" + delimiter + "' " + op + " " + quotedFile + "\n"
                + text + "\n" + delimiter + "\nchmod 755 " + quotedFile);
    }

    public String execute(String... arguments) {
        StringBuilder cmd = new StringBuilder(RootUtils.shellQuote(mFile));
        for (String arg : arguments) {
            cmd.append(" ").append(RootUtils.shellQuote(arg));
        }
        return mSU.runCommand(cmd.toString());
    }

    public void delete() {
        mSU.runCommand("rm -r " + RootUtils.shellQuote(mFile));
    }

    public List<String> list() {
        List<String> list = new ArrayList<>();
        FileSystemManager fs = RootUtils.getRemoteFileSystem();
        if (fs != null) {
            String[] files = fs.getFile(mFile).list();
            if (files != null) {
                Arrays.sort(files);
                Collections.addAll(list, files);
            }
            return list;
        }
        String quoted = RootUtils.shellQuote(mFile);
        String files = mSU.runCommand("[ -d " + quoted + " ] && ls -1 " + quoted);
        if (!files.isEmpty()) {
            for (String file : files.split("\\r?\\n")) {
                if (!file.isEmpty()) {
                    list.add(file);
                }
            }
        }
        return list;
    }

    public List<RootFile> listFiles() {
        List<RootFile> list = new ArrayList<>();
        String prefix = mFile.equals("/") ? mFile : mFile + "/";
        for (String file : list()) {
            list.add(new RootFile(prefix + file, mSU));
        }
        return list;
    }

    public boolean isDirectory() {
        FileSystemManager fs = RootUtils.getRemoteFileSystem();
        if (fs != null) {
            return fs.getFile(mFile).isDirectory();
        }
        return "true".equals(mSU.runCommand("[ -d " + RootUtils.shellQuote(mFile) + " ] && echo true"));
    }

    public RootFile getParentFile() {
        return new RootFile(new File(mFile).getParent(), mSU);
    }

    public RootFile getRealPath() {
        FileSystemManager fs = RootUtils.getRemoteFileSystem();
        if (fs != null) {
            try {
                return new RootFile(fs.getFile(mFile).getCanonicalPath(), mSU);
            } catch (IOException ignored) {
            }
        }
        return new RootFile(mSU.runCommand("realpath " + RootUtils.shellQuote(mFile)), mSU);
    }

    public boolean exists() {
        FileSystemManager fs = RootUtils.getRemoteFileSystem();
        if (fs != null) {
            return fs.getFile(mFile).exists();
        }
        return "true".equals(mSU.runCommand("[ -e " + RootUtils.shellQuote(mFile) + " ] && echo true"));
    }

    public String readFile() {
        FileSystemManager fs = RootUtils.getRemoteFileSystem();
        if (fs != null) {
            try (InputStream in = fs.getFile(mFile).newInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
                return out.toString(StandardCharsets.UTF_8.name()).trim();
            } catch (IOException ignored) {
                return "";
            }
        }
        return mSU.runCommand("cat " + RootUtils.shellQuote(mFile));
    }

    @Override
    public String toString() {
        return mFile;
    }
}
