import { fileIo as fs } from '@kit.CoreFileKit';
import { BusinessError } from '@kit.BasicServicesKit';

export interface OperationResult {
  ok: boolean;
  conflict: boolean;
  message: string;
  target: string;
}

async function exists(path: string): Promise<boolean> {
  try {
    await fs.lstat(path);
    return true;
  } catch (error) {
    if ((error as BusinessError).code === 13900002) return false;
    throw new Error((error as BusinessError).message);
  }
}

// Never traverse symbolic links or copy special files into a directory tree.
async function copyTree(source: string, target: string): Promise<void> {
  const stat = await fs.lstat(source);
  if (stat.isSymbolicLink()) throw new Error('Unsupported symbolic link');
  if (stat.isFile()) {
    await fs.copyFile(source, target);
    return;
  }
  if (!stat.isDirectory()) throw new Error('Unsupported file type');
  await fs.mkdir(target);
  const names = await fs.listFile(source);
  for (const name of names) {
    await copyTree(source + '/' + name, target + '/' + name);
  }
}

async function publishCopy(source: string, parent: string, name: string, directory: boolean): Promise<void> {
  // copyFile always truncates existing files. Only use it inside our own staging directory.
  const staging = await fs.mkdtemp(parent + '/.fileharbor-XXXXXX');
  try {
    const staged = staging + '/' + name;
    await copyTree(source, staged);
    if (directory) {
      await fs.moveDir(staged, parent, 0);
    } else {
      await fs.moveFile(staged, parent + '/' + name, 1);
    }
  } finally {
    await fs.rmdir(staging);
  }
}

export async function runLocalOperation(args: Record<string, Object>): Promise<OperationResult> {
  let target = '';
  try {
    const source = String(args['source'] ?? '');
    const op = String(args['op'] ?? '');
    const parent = String(args['parent'] ?? '');
    const name = String(args['name'] ?? '');
    const overwrite = args['overwrite'] === true || args['overwrite'] === 'true';
    if (!source.startsWith('/') || source.endsWith('/') || source.split('/').includes('..')) {
      throw new Error('Invalid source');
    }
    const stat = await fs.lstat(source);
    if (op === 'delete') {
      if (stat.isDirectory() && !stat.isSymbolicLink()) await fs.rmdir(source);
      else await fs.unlink(source);
      return { ok: true, conflict: false, target, message: '' };
    }
    if (!parent.startsWith('/') || parent.split('/').includes('..') || !name || name.includes('/') ||
        name === '.' || name === '..' || name.includes('\u0000')) throw new Error('Invalid destination');
    if (stat.isSymbolicLink() || (!stat.isFile() && !stat.isDirectory())) throw new Error('Unsupported file type');
    if (parent === source || parent.startsWith(source + '/')) throw new Error('Destination inside source');
    if (!(await fs.lstat(parent)).isDirectory()) throw new Error('Invalid destination directory');
    target = parent + '/' + name;
    if (source === target && (op === 'rename' || op === 'move')) {
      return { ok: true, conflict: false, target, message: '' };
    }
    if (await exists(target)) {
      if (!overwrite) return { ok: false, conflict: true, target, message: '' };
      if (stat.isDirectory()) await fs.rmdir(target);
      else await fs.unlink(target);
    }
    if (op === 'copy') {
      await publishCopy(source, parent, name, stat.isDirectory());
    } else if (op === 'move' || op === 'rename') {
      if (stat.isFile()) {
        await fs.moveFile(source, target, 1);
      } else if (source.substring(source.lastIndexOf('/') + 1) === name) {
        await fs.moveDir(source, parent, 0);
      } else {
        await fs.rename(source, target);
      }
    } else throw new Error('Unknown file operation');
    return { ok: true, conflict: false, target, message: '' };
  } catch (error) {
    const failure = error as BusinessError;
    return { ok: false, conflict: failure.code === 13900015, target, message: failure.message || String(error) };
  }
}
