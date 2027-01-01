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

import java.io.File;
import java.util.ArrayList;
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
        mSU.runCommand("mkdir -p '" + mFile + "'");
    }

    public void cp(String path) {
        mSU.runCommand("cp -r '" + mFile + "' '" + path + "'");
    }

    public void write(String text, boolean append) {
        String op = append ? ">>" : ">";
        mSU.runCommand("cat << 'HKTWEAKS_EOF' " + op + " '" + mFile + "'\n"
                + text + "\nHKTWEAKS_EOF\nchmod 755 '" + mFile + "'");
    }

    public String execute(String... arguments) {
        StringBuilder args = new StringBuilder();
        for (String arg : arguments) {
            args.append(" \"").append(arg).append("\"");
        }
        return mSU.runCommand(mFile + args);
    }

    public void delete() {
        mSU.runCommand("rm -r '" + mFile + "'");
    }

    public List<String> list() {
        List<String> list = new ArrayList<>();
        String files = mSU.runCommand("[ -d '" + mFile + "' ] && ls -1 '" + mFile + "'");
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
        return "true".equals(mSU.runCommand("[ -d '" + mFile + "' ] && echo true"));
    }

    public RootFile getParentFile() {
        return new RootFile(new File(mFile).getParent(), mSU);
    }

    public RootFile getRealPath() {
        return new RootFile(mSU.runCommand("realpath '" + mFile + "'"), mSU);
    }

    public boolean exists() {
        return "true".equals(mSU.runCommand("[ -e '" + mFile + "' ] && echo true"));
    }

    public String readFile() {
        return mSU.runCommand("cat '" + mFile + "'");
    }

    @Override
    public String toString() {
        return mFile;
    }
}
