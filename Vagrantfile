Vagrant.configure("2") do |config|
  config.vm.box = "ubuntu/jammy64"
  
  config.vm.network "private_network", ip: "192.168.56.73"

  config.vm.provider "virtualbox" do |vb|
    vb.cpus = 6
    vb.memory = 8144
  end

end
