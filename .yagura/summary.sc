@main def exec(cpgFile: String) = {
  importCpg(cpgFile)
  println("YAGURA_METHODS=" + cpg.method.internal.size)
  println("YAGURA_CALLS=" + cpg.call.size)
  println("YAGURA_FILES=" + cpg.file.size)
}
